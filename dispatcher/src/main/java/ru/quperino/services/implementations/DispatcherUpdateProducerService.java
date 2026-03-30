package ru.quperino.services.implementations;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.log4j.Log4j2;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import ru.quperino.services.DispatcherUpdateProducer;

@Service
@Log4j2
public class DispatcherUpdateProducerService implements DispatcherUpdateProducer {
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public DispatcherUpdateProducerService(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void produce(String rabbitQueue, Object data) {
        try {
            String json = objectMapper.writeValueAsString(data);
            rabbitTemplate.convertAndSend(rabbitQueue, json);
            if (data instanceof Update update) {
                if (update.getMessage() != null) {
                    log.debug("Отправлено текстовое сообщение в JSON: {}", json);
                } else if (update.hasCallbackQuery()) {
                    log.debug("Отправлен callbackQuery в JSON: {}", json);
                }
            } else if (data instanceof CallbackQuery) {
                log.debug("Отправлен CallbackQuery в JSON: {}", json);
            }
        } catch (JsonProcessingException e) {
            log.error("Ошибка сериализации объекта", e);
        }
    }
}