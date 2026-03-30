package ru.quperino.services.implementations;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.log4j.Log4j2;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import ru.quperino.dto.SolutionCheckRequest;
import ru.quperino.dto.SolutionCheckResponse;
import ru.quperino.entities.ApplicationUser;
import ru.quperino.entities.UserTaskSolution;
import ru.quperino.entities.enums.SolutionStatus;
import ru.quperino.entities.enums.UserStateEnum;
import ru.quperino.repositories.UserTaskSolutionRepository;
import ru.quperino.services.*;

import java.time.LocalDateTime;
import java.util.Optional;

import static ru.quperino.model.RabbitQueue.*;

@Service
@Log4j2
public class NodeAnswerConsumerService implements NodeAnswerConsumer, AIConsumer, CallbackConsumer {
    private final NodeMainService mainService;
    private final AIEvaluationService aiEvaluationService;
    private final CallbackQueryProcessor callbackProcessor;
    private final NodeUpdateProducerService updateProducer;
    private final UserTaskSolutionRepository solutionRepository;
    private final UserService userService;
    private final TasksMenuService tasksMenuService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public NodeAnswerConsumerService(NodeMainService mainService,
                                     AIEvaluationService aiEvaluationService,
                                     CallbackQueryProcessor callbackProcessor,
                                     NodeUpdateProducerService updateProducer,
                                     UserTaskSolutionRepository solutionRepository,
                                     UserService userService,
                                     TasksMenuService tasksMenuService) {
        this.mainService = mainService;
        this.aiEvaluationService = aiEvaluationService;
        this.callbackProcessor = callbackProcessor;
        this.updateProducer = updateProducer;
        this.solutionRepository = solutionRepository;
        this.userService = userService;
        this.tasksMenuService = tasksMenuService;
    }

    @RabbitListener(queues = TEXT_MESSAGE_UPDATE)
    @Override
    public void consumeTextMessagesUpdates(String jsonUpdate) {
        log.debug("NODE: Получено текстовое сообщение: {}", jsonUpdate);
        try {
            Update update = objectMapper.readValue(jsonUpdate, Update.class);
            mainService.processTextMassage(update);
        } catch (Exception e) {
            log.error("Ошибка десериализации Update из JSON", e);
        }
    }

    @RabbitListener(queues = CALLBACK_QUERY_UPDATE)
    @Override
    public void consumeCallback(String jsonCallback) {
        log.debug("NODE: consumeCallback вызван с JSON: {}", jsonCallback);
        try {
            CallbackQuery callbackQuery = objectMapper.readValue(jsonCallback, CallbackQuery.class);
            callbackProcessor.processCallback(callbackQuery);
        } catch (Exception e) {
            log.error("Ошибка десериализации CallbackQuery из JSON", e);
        }
    }

    @RabbitListener(queues = SOLUTION_CHECK_QUEUE)
    @Override
    public void consumeSolutionCheck(String jsonRequest) {
        log.debug("NODE: Получен запрос на проверку решения: {}", jsonRequest);
        SolutionCheckRequest request = null;
        try {
            request = objectMapper.readValue(jsonRequest, SolutionCheckRequest.class);
            log.debug("Проверка решения для задачи {}", request.getTaskId());

            // Первая проверка: решение должно быть в статусе PROCESSING
            if (solutionRepository.findByUser_IdAndTask_IdAndStatus(
                    request.getUserId(), request.getTaskId(), SolutionStatus.PROCESSING).isEmpty()) {
                log.debug("Решение уже не в статусе PROCESSING, пропускаем ответ. Возможно, отменено.");
                return;
            }

            // Вызов AI (длительная операция)
            SolutionCheckResponse response = aiEvaluationService.evaluate(request);
            String analysisText = buildAnalysisText(response);
            boolean isSuccess = "valid".equals(response.getStatus());

            // Повторная проверка статуса после получения ответа от AI
            Optional<UserTaskSolution> freshSolutionOpt = solutionRepository.findByUser_IdAndTask_IdAndStatus(
                    request.getUserId(), request.getTaskId(), SolutionStatus.PROCESSING);
            if (freshSolutionOpt.isEmpty()) {
                log.debug("Решение было отменено во время проверки, ответ не отправляется.");
                return;
            }
            UserTaskSolution freshSolution = freshSolutionOpt.get();

            // Отправка результата пользователю
            SendMessage analysisMessage = new SendMessage();
            analysisMessage.setChatId(request.getChatId());
            analysisMessage.setText(analysisText);
            updateProducer.producerAnswer(analysisMessage);

            // Отправка меню задач
            tasksMenuService.sendTasksMenu(request.getChatId());

            // Обновление записи решения
            freshSolution.setStatus(isSuccess ? SolutionStatus.COMPLETED : SolutionStatus.FAILED);
            freshSolution.setAiFeedback(analysisText);
            freshSolution.setCompletedAt(LocalDateTime.now());
            solutionRepository.save(freshSolution);
            log.debug("Обновлена запись решения id={}", freshSolution.getId());

            // Перевод пользователя в BASIC_STATE
            ApplicationUser user = userService.findOrCreateUserById(request.getUserId());
            if (user != null) {
                userService.updateUserState(user, UserStateEnum.BASIC_STATE);
            }
        } catch (Exception e) {
            log.error("Ошибка при обработке запроса на проверку решения", e);
            try {
                if (request != null) {
                    // Обновляем статус решения на FAILED, если оно ещё в PROCESSING
                    Optional<UserTaskSolution> solutionOpt = solutionRepository.findByUser_IdAndTask_IdAndStatus(
                            request.getUserId(), request.getTaskId(), SolutionStatus.PROCESSING);
                    if (solutionOpt.isPresent()) {
                        UserTaskSolution solution = solutionOpt.get();
                        solution.setStatus(SolutionStatus.FAILED);
                        solution.setAiFeedback("Техническая ошибка при проверке");
                        solution.setCompletedAt(LocalDateTime.now());
                        solutionRepository.save(solution);
                    }

                    // Отправляем сообщение об ошибке пользователю
                    String errorText = "Не удалось проверить решение из-за технической ошибки.";
                    SendMessage errorMsg = new SendMessage();
                    errorMsg.setChatId(request.getChatId());
                    errorMsg.setText(errorText);
                    updateProducer.producerAnswer(errorMsg);

                    // Отправляем меню задач
                    tasksMenuService.sendTasksMenu(request.getChatId());

                    // Переводим пользователя в BASIC_STATE
                    ApplicationUser user = userService.findOrCreateUserById(request.getUserId());
                    if (user != null) {
                        userService.updateUserState(user, UserStateEnum.BASIC_STATE);
                    }
                } else {
                    log.error("Не удалось десериализовать request, невозможно отправить сообщение об ошибке");
                }
            } catch (Exception ex) {
                log.error("Не удалось обработать ошибку проверки решения", ex);
            }
        }
    }

    private String buildAnalysisText(SolutionCheckResponse response) {
        if ("valid".equals(response.getStatus())) {
            return "Решение верно!\n" + response.getMessage() +
                    (response.getSuggestions() != null && !response.getSuggestions().isEmpty()
                            ? "\nСоветы по улучшению: " + response.getSuggestions()
                            : "");
        } else {
            return "Решение неверно.\n" + response.getMessage() +
                    (response.getSuggestions() != null && !response.getSuggestions().isEmpty()
                            ? "\n" + response.getSuggestions()
                            : "");
        }
    }
}
