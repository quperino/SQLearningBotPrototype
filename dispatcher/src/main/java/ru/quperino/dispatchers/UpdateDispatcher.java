package ru.quperino.dispatchers;

import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import ru.quperino.services.implementations.DispatcherUpdateProducerService;
import ru.quperino.utils.MessageUtil;

import static ru.quperino.model.RabbitQueue.CALLBACK_QUERY_UPDATE;
import static ru.quperino.model.RabbitQueue.TEXT_MESSAGE_UPDATE;

@Component
@Log4j2
public class UpdateDispatcher {
    private final MessageUtil messageUtil;
    private final DispatcherUpdateProducerService updateProducer;

    @Autowired
    public UpdateDispatcher(MessageUtil messageUtil, DispatcherUpdateProducerService updateProducer) {
        this.messageUtil = messageUtil;
        this.updateProducer = updateProducer;
    }

    // Первичная валидация входящих данных
    public SendMessage processUpdate(Update update) {
        if (update == null) {
            log.error("Получен update, содержащий в себе только null");
            return null;
        }

        // У Telegram могут быть разные типы входящих данных: сообщения из приватных чатов, отредактированные сообщения из приватных чатов,
        // сообщения из каналов/групп и так далее. В рамках этого приложения будут обрабатываться только первичные (неотредактированные) сообщения
        // из приватных чатов. При получении других типов - будет ошибка.
        if (update.getMessage() != null && update.getMessage().hasText()) {
            return processTextMessage(update);
        } else if (update.hasCallbackQuery()) {
            return processCallbackQuery(update);
        } else {
            log.warn("Получено обновление без текста или callback: {}", update);
            return null;
        }
    }

    private SendMessage processCallbackQuery(Update update) {
        updateProducer.produce(CALLBACK_QUERY_UPDATE, update.getCallbackQuery());
        return null;
    }

    private SendMessage processTextMessage(Update update) {
        updateProducer.produce(TEXT_MESSAGE_UPDATE, update);
        return messageUtil.generateSendMessageWithText(update, "Текст принят! Обработка...");
    }

    private SendMessage setUnsupportedMessageTypeView(Update update) {
        return messageUtil.generateSendMessageWithText(update, "Неподдерживаемый тип сообщения!");
    }
}
