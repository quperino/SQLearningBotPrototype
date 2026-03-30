package ru.quperino.services.implementations;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.log4j.Log4j2;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage;
import ru.quperino.dto.EditMessageReplyMarkupRequest;
import ru.quperino.dto.SolutionCheckRequest;
import ru.quperino.services.NodeUpdateProducer;

import java.util.HashMap;
import java.util.Map;

import static ru.quperino.model.RabbitQueue.*;

@Service
@Log4j2
public class NodeUpdateProducerService implements NodeUpdateProducer {
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public NodeUpdateProducerService(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    private void sendWithType(String type, Object payload) {
        try {
            Map<String, Object> wrapper = new HashMap<>();
            wrapper.put("type", type);
            wrapper.put("data", payload);
            String json = objectMapper.writeValueAsString(wrapper);
            log.debug("Отправка сообщения типа {} в очередь ANSWER_MESSAGE: {}", type, json);
            rabbitTemplate.convertAndSend(ANSWER_MESSAGE, json);
        } catch (JsonProcessingException e) {
            log.error("Ошибка сериализации сообщения типа {}", type, e);
        }
    }

    @Override
    public void producerAnswer(SendMessage sendMessage) {
        sendWithType("SEND_MESSAGE", sendMessage);
    }

    @Override
    public void produceDeleteMessage(DeleteMessage deleteMessage) {
        sendWithType("DELETE_MESSAGE", deleteMessage);
    }

    @Override
    public void produceSolutionCheck(SolutionCheckRequest request) {
        try {
            String json = objectMapper.writeValueAsString(request);
            log.debug("Отправка SolutionCheckRequest в очередь SOLUTION_CHECK_QUEUE: {}", json);
            rabbitTemplate.convertAndSend(SOLUTION_CHECK_QUEUE, json);
        } catch (JsonProcessingException e) {
            log.error("Ошибка сериализации SolutionCheckRequest", e);
        }
    }

    @Override
    public void produceEditMessageReplyMarkup(String chatId, Integer messageId) {
        EditMessageReplyMarkupRequest request = new EditMessageReplyMarkupRequest(chatId, messageId);
        sendWithType("EDIT_MESSAGE_REPLY_MARKUP", request);
    }
}
