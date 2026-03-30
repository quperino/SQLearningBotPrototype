package ru.quperino.services.implementations;

import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import ru.quperino.dto.SolutionCheckRequest;
import ru.quperino.entities.ApplicationUser;
import ru.quperino.entities.Task;
import ru.quperino.entities.UserTaskSolution;
import ru.quperino.entities.enums.SolutionStatus;
import ru.quperino.repositories.UserTaskSolutionRepository;
import ru.quperino.services.MessageService;
import ru.quperino.services.NodeMainService;
import ru.quperino.services.TaskService;
import ru.quperino.services.UserService;
import ru.quperino.utils.KeyboardHelper;

import java.util.List;
import java.util.Optional;

import static ru.quperino.entities.enums.UserStateEnum.*;
import static ru.quperino.services.enums.ServiceCommandsEnum.*;

@Service
@Log4j2
public class NodeMainServiceImplementation implements NodeMainService {
    private final UserService userService;
    private final TaskService taskService;
    private final MessageService messageService;
    private final NodeUpdateProducerService updateProducer;
    private final UserTaskSolutionRepository solutionRepository;

    @Autowired
    public NodeMainServiceImplementation(UserService userService,
                                         TaskService taskService,
                                         MessageService messageService,
                                         NodeUpdateProducerService updateProducer,
                                         UserTaskSolutionRepository solutionRepository) {
        this.userService = userService;
        this.taskService = taskService;
        this.messageService = messageService;
        this.updateProducer = updateProducer;
        this.solutionRepository = solutionRepository;
    }

    @Override
    public void processTextMassage(Update update) {
        var telegramMessage = update.getMessage();
        var telegramUser = telegramMessage.getFrom();
        var chatId = telegramMessage.getChatId();
        var text = telegramMessage.getText();

        String trimmedText = text != null ? text.trim() : "";
        log.debug("processTextMassage: получен текст: '{}'", trimmedText);

        ApplicationUser user = userService.findOrCreateUser(telegramUser);
        messageService.saveUserMessage(user, telegramMessage);
        log.debug("Текущее состояние пользователя: {}", user.getUserState());

        // Команды
        if (trimmedText.equals(START.toString())) {
            log.debug("Обработка команды START");
            handleStart(user, chatId);
            return;
        }
        if (trimmedText.equals("/reset")) {
            log.debug("Обработка команды RESET");
            handleReset(user, chatId);
            return;
        }
        if (trimmedText.equals(CANCEL.toString())) {
            log.debug("Обработка команды CANCEL");
            handleCancel(user, chatId);
            return;
        }
        if (trimmedText.equals(HELP.toString())) {
            log.debug("Обработка команды HELP");
            sendHelp(user, chatId);
            return;
        }
        if (trimmedText.equals(REGISTRATION.toString())) {
            log.debug("Обработка команды REGISTRATION");
            userService.updateUserState(user, WAIT_FOR_EMAIL_STATE);
            sendTextMessage(user, chatId, "Введите ваш email для регистрации:");
            return;
        }

        // Проверка состояния WAIT_FOR_TASK_SOLUTION_STATE
        if (user.getUserState() == WAIT_FOR_TASK_SOLUTION_STATE) {
            Optional<UserTaskSolution> activeSolution = findActiveSolution(user);
            if (activeSolution.isEmpty()) {
                log.debug("Нет активного решения, сбрасываем состояние в BASIC_STATE");
                userService.updateUserState(user, BASIC_STATE);
                sendTextMessage(user, chatId, "Сессия решения задачи истекла. Выберите задачу из меню.");
                sendTasksMenu(user, chatId);
                return;
            }
        }

        // Обработка по состоянию
        switch (user.getUserState()) {
            case BASIC_STATE:
                sendTextMessage(user, chatId, "Неизвестная команда. Введите /help.");
                break;
            case WAIT_FOR_EMAIL_STATE:
                handleEmailRegistration(user, trimmedText, chatId);
                break;
            case WAIT_FOR_TASK_SOLUTION_STATE:
                handleSolutionSubmission(user, trimmedText, chatId);
                break;
            default:
                sendTextMessage(user, chatId, "Неизвестная ошибка. Введите /cancel.");
        }
    }

    private void handleStart(ApplicationUser user, Long chatId) {
        log.debug("handleStart: сброс сессии, email сохраняется");
        userService.clearUserSession(user);

        if (user.getEmail() == null) {
            log.debug("Email отсутствует, запрашиваем");
            userService.updateUserState(user, WAIT_FOR_EMAIL_STATE);
            sendTextMessage(user, chatId, "Введите ваш email для регистрации:");
        } else {
            log.debug("Email есть, показываем меню задач");
            sendWelcomeAndTasks(user, chatId);
        }
    }

    private void handleReset(ApplicationUser user, Long chatId) {
        log.debug("handleReset: полный сброс данных пользователя");
        userService.resetUserData(user);
        userService.updateUserState(user, WAIT_FOR_EMAIL_STATE);
        sendTextMessage(user, chatId, "Выполнен полный сброс. Введите email для регистрации:");
    }

    private Optional<UserTaskSolution> findActiveSolution(ApplicationUser user) {
        Optional<UserTaskSolution> pending = solutionRepository.findTopByUserAndStatusOrderByCreatedAtDesc(user, SolutionStatus.PENDING);
        if (pending.isPresent()) return pending;
        return solutionRepository.findTopByUserAndStatusOrderByCreatedAtDesc(user, SolutionStatus.PROCESSING);
    }

    private void handleCancel(ApplicationUser user, Long chatId) {
        findActiveSolution(user).ifPresent(s -> {
            s.setStatus(SolutionStatus.CANCELLED);
            solutionRepository.save(s);
        });
        userService.updateUserState(user, BASIC_STATE);
        sendTextMessage(user, chatId, "Команда отменена.");
        sendTasksMenu(user, chatId);
    }

    private void handleEmailRegistration(ApplicationUser user, String email, Long chatId) {
        if (userService.isEmailValid(email)) {
            userService.registerEmail(user, email);
            sendWelcomeAndTasks(user, chatId);
        } else {
            sendTextMessage(user, chatId, "Некорректный email. Попробуйте ещё раз.");
        }
    }

    private void handleSolutionSubmission(ApplicationUser user, String solutionText, Long chatId) {
        var active = findActiveSolution(user);
        if (active.isEmpty()) {
            sendTextMessage(user, chatId, "У вас нет активной задачи. Выберите задачу из меню.");
            userService.updateUserState(user, BASIC_STATE);
            sendTasksMenu(user, chatId);
            return;
        }

        UserTaskSolution solution = active.get();
        Task task = solution.getTask();

        if (solution.getStatus() == SolutionStatus.PROCESSING) {
            sendTextMessage(user, chatId, "Ваше решение уже проверяется, подождите.");
            return;
        }

        solution.setStatus(SolutionStatus.PROCESSING);
        solutionRepository.save(solution);

        sendTextMessage(user, chatId, "Решение принято! Проверяется...");

        updateProducer.produceSolutionCheck(new SolutionCheckRequest(
                task.getId(), task.getText(), solutionText, chatId, user.getId(), null));
    }

    private void sendWelcomeAndTasks(ApplicationUser user, Long chatId) {
        sendTextMessage(user, chatId, "Добро пожаловать! Выберите задачу.");
        sendTasksMenu(user, chatId);
    }

    private void sendTasksMenu(ApplicationUser user, Long chatId) {
        List<Task> tasks = taskService.getAllTasks();
        if (tasks.isEmpty()) {
            sendTextMessage(user, chatId, "Задачи пока не добавлены.");
            return;
        }
        SendMessage msg = new SendMessage();
        msg.setChatId(chatId);
        msg.setText("Выберите задачу:");
        msg.setReplyMarkup(KeyboardHelper.createTasksKeyboard(tasks));
        updateProducer.producerAnswer(msg);
        messageService.saveBotMessage(user, "Выберите задачу:");
    }

    private void sendHelp(ApplicationUser user, Long chatId) {
        sendTextMessage(user, chatId, "/start - начать\n/reset - полный сброс\n/help - помощь\n/cancel - отмена\n/registration - регистрация email");
    }

    private void sendTextMessage(ApplicationUser user, Long chatId, String text) {
        SendMessage msg = new SendMessage();
        msg.setChatId(chatId);
        msg.setText(text);
        updateProducer.producerAnswer(msg);
        messageService.saveBotMessage(user, text);
    }
}
