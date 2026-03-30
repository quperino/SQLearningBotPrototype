package ru.quperino.services.implementations;

import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.MaybeInaccessibleMessage;
import ru.quperino.controllers.TelegramBotController;
import ru.quperino.entities.ApplicationUser;
import ru.quperino.entities.ButtonClick;
import ru.quperino.entities.Task;
import ru.quperino.entities.UserTaskSolution;
import ru.quperino.entities.enums.SolutionStatus;
import ru.quperino.repositories.ButtonClickRepository;
import ru.quperino.repositories.UserTaskSolutionRepository;
import ru.quperino.services.CallbackQueryProcessor;
import ru.quperino.services.TaskService;
import ru.quperino.services.UserService;
import ru.quperino.utils.KeyboardHelper;

import java.time.LocalDateTime;
import java.util.List;

import static ru.quperino.entities.enums.UserStateEnum.BASIC_STATE;
import static ru.quperino.entities.enums.UserStateEnum.WAIT_FOR_TASK_SOLUTION_STATE;

@Service
@Log4j2
public class CallbackQueryProcessorImpl implements CallbackQueryProcessor {
    private final TaskService taskService;
    private final UserService userService;
    private final UserTaskSolutionRepository solutionRepository;
    private final ButtonClickRepository buttonClickRepository;
    private final NodeUpdateProducerService updateProducer;
    private final TelegramBotController botController;

    @Autowired
    public CallbackQueryProcessorImpl(TaskService taskService,
                                      UserService userService,
                                      UserTaskSolutionRepository solutionRepository,
                                      ButtonClickRepository buttonClickRepository,
                                      NodeUpdateProducerService updateProducer,
                                      TelegramBotController botController) {
        this.taskService = taskService;
        this.userService = userService;
        this.solutionRepository = solutionRepository;
        this.buttonClickRepository = buttonClickRepository;
        this.updateProducer = updateProducer;
        this.botController = botController;
    }

    @Override
    public void processCallback(CallbackQuery callbackQuery) {
        String data = callbackQuery.getData();
        MaybeInaccessibleMessage originalMessage = callbackQuery.getMessage();
        ApplicationUser user = userService.findOrCreateUser(callbackQuery.getFrom());

        // Сохраняем клик
        ButtonClick click = ButtonClick.builder()
                .user(user)
                .buttonName(data)
                .createdAt(LocalDateTime.now())
                .build();
        buttonClickRepository.save(click);

        // Отвечаем на callback (убираем "часики")
        botController.sendAnswerCallbackQuery(callbackQuery.getId(), null);

        String chatId;
        Integer messageId = null;
        if (originalMessage == null) {
            chatId = callbackQuery.getFrom().getId().toString();
            log.warn("CallbackQuery без сообщения, используем userId как chatId: {}", chatId);
        } else {
            chatId = originalMessage.getChatId().toString();
            messageId = originalMessage.getMessageId();
        }

        log.debug("processCallback: data={}, chatId={}, messageId={}, userState={}",
                data, chatId, messageId, user.getUserState());

        // Обработка выбора задачи
        if (data.startsWith("task_")) {
            if (user.getUserState() != BASIC_STATE && user.getUserState() != WAIT_FOR_TASK_SOLUTION_STATE) {
                log.debug("Некорректное состояние {} для выбора задачи. Удаляем сообщение.", user.getUserState());
                if (messageId != null) {
                    DeleteMessage deleteMsg = new DeleteMessage(chatId, messageId);
                    updateProducer.produceDeleteMessage(deleteMsg);
                }
                return;
            }

            Long taskId = Long.parseLong(data.substring(5));
            Task task = taskService.getTaskById(taskId);
            if (task == null) {
                log.error("Задача с id {} не найдена", taskId);
                return;
            }

            // Удаляем исходное сообщение со списком задач
            if (messageId != null) {
                DeleteMessage deleteMsg = new DeleteMessage(chatId, messageId);
                updateProducer.produceDeleteMessage(deleteMsg);
                log.debug("Удалено сообщение со списком задач: chatId={}, messageId={}", chatId, messageId);
            }

            // Отменяем все активные решения (PENDING) для этого пользователя
            List<UserTaskSolution> pendingSolutions = solutionRepository.findByUserAndStatus(user, SolutionStatus.PENDING);
            for (UserTaskSolution sol : pendingSolutions) {
                sol.setStatus(SolutionStatus.CANCELLED);
                solutionRepository.save(sol);
            }

            // Создаём новое решение
            UserTaskSolution solution = UserTaskSolution.builder()
                    .user(user)
                    .task(task)
                    .status(SolutionStatus.PENDING)
                    .createdAt(LocalDateTime.now())
                    .build();
            solutionRepository.save(solution);

            // Меняем состояние пользователя
            userService.updateUserState(user, WAIT_FOR_TASK_SOLUTION_STATE);

            // Отправляем текст задачи и кнопку "Вернуться"
            SendMessage sendMessage = new SendMessage();
            sendMessage.setChatId(chatId);
            sendMessage.setText(task.getText());
            sendMessage.setReplyMarkup(KeyboardHelper.createBackToTasksButton());
            updateProducer.producerAnswer(sendMessage);
        }
        // Обработка возврата к списку задач
        else if ("back_to_tasks".equals(data)) {
            // Проверяем, есть ли решение в статусе PROCESSING
            List<UserTaskSolution> processing = solutionRepository.findByUserAndStatus(user, SolutionStatus.PROCESSING);
            if (!processing.isEmpty()) {
                log.debug("Решение уже проверяется, возврат к списку задач запрещён");
                SendMessage warnMsg = new SendMessage(chatId, "Ваше решение уже проверяется, подождите.");
                updateProducer.producerAnswer(warnMsg);
                return; // не удаляем сообщение, не отменяем решение
            }

            if (user.getUserState() != WAIT_FOR_TASK_SOLUTION_STATE) {
                log.debug("Некорректное состояние {} для возврата. Удаляем сообщение.", user.getUserState());
                if (messageId != null) {
                    DeleteMessage deleteMsg = new DeleteMessage(chatId, messageId);
                    updateProducer.produceDeleteMessage(deleteMsg);
                }
                return;
            }

            // Отменяем все активные решения (PENDING)
            List<UserTaskSolution> pending = solutionRepository.findByUserAndStatus(user, SolutionStatus.PENDING);
            for (UserTaskSolution sol : pending) {
                sol.setStatus(SolutionStatus.CANCELLED);
                solutionRepository.save(sol);
            }

            // Сбрасываем состояние пользователя
            userService.updateUserState(user, BASIC_STATE);

            // Удаляем текущее сообщение с задачей
            if (messageId != null) {
                DeleteMessage deleteMsg = new DeleteMessage(chatId, messageId);
                updateProducer.produceDeleteMessage(deleteMsg);
                log.debug("Удалено сообщение с задачей: chatId={}, messageId={}", chatId, messageId);
            }

            // Отправляем меню задач
            sendTasksMenu(chatId);
        }
    }

    private void sendTasksMenu(String chatId) {
        List<Task> tasks = taskService.getAllTasks();
        SendMessage sendMessage = new SendMessage();
        sendMessage.setChatId(chatId);
        if (tasks.isEmpty()) {
            sendMessage.setText("Задачи пока не добавлены.");
        } else {
            sendMessage.setText("Выберите задачу:");
            sendMessage.setReplyMarkup(KeyboardHelper.createTasksKeyboard(tasks));
        }
        updateProducer.producerAnswer(sendMessage);
    }
}
