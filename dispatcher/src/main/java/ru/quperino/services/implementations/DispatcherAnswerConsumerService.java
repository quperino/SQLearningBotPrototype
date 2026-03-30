package ru.quperino.services.implementations;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.log4j.Log4j2;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage;
import ru.quperino.controllers.TelegramBotController;
import ru.quperino.dto.EditMessageReplyMarkupRequest;
import ru.quperino.services.DispatcherAnswerConsumer;

import java.util.Map;

import static ru.quperino.model.RabbitQueue.ANSWER_MESSAGE;

@Service
@Log4j2
public class DispatcherAnswerConsumerService implements DispatcherAnswerConsumer {
    private final TelegramBotController telegramBotController;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public DispatcherAnswerConsumerService(TelegramBotController telegramBotController) {
        this.telegramBotController = telegramBotController;
    }

    @Override
    @RabbitListener(queues = ANSWER_MESSAGE)
    public void consume(Message message) {
        String json = new String(message.getBody());
        log.debug("consume: получен JSON: {}", json);

        try {
            Map<String, Object> wrapper = objectMapper.readValue(json, Map.class);
            String type = (String) wrapper.get("type");
            Object data = wrapper.get("data");

            if (type == null) {
                log.warn("Сообщение без поля type: {}", json);
                return;
            }

            switch (type) {
                case "SEND_MESSAGE":
                    SendMessage sendMessage = objectMapper.convertValue(data, SendMessage.class);
                    log.debug("Распарсен SendMessage: chatId={}, text={}", sendMessage.getChatId(), sendMessage.getText());
                    telegramBotController.sendAnswerMessage(sendMessage);
                    break;
                case "DELETE_MESSAGE":
                    DeleteMessage deleteMessage = objectMapper.convertValue(data, DeleteMessage.class);
                    log.debug("Распарсен DeleteMessage: chatId={}, messageId={}", deleteMessage.getChatId(), deleteMessage.getMessageId());
                    telegramBotController.sendDeleteMessage(deleteMessage);
                    break;
                case "EDIT_MESSAGE_REPLY_MARKUP":
                    EditMessageReplyMarkupRequest editRequest = objectMapper.convertValue(data, EditMessageReplyMarkupRequest.class);
                    log.debug("Распарсен EditMessageReplyMarkupRequest: chatId={}, messageId={}", editRequest.getChatId(), editRequest.getMessageId());
                    telegramBotController.sendEditMessageReplyMarkup(editRequest);
                    break;
                default:
                    log.warn("Неизвестный тип сообщения: {}", type);
            }
        } catch (Exception e) {
            log.error("Ошибка десериализации: {}", json, e);
        }
    }
}
