package ru.quperino.controllers;

import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageReplyMarkup;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import ru.quperino.dispatchers.UpdateDispatcher;
import ru.quperino.dto.EditMessageReplyMarkupRequest;

@Component
@Log4j2
public class TelegramBotController extends TelegramLongPollingBot {
    private final String botUsername;
    private final UpdateDispatcher updateDispatcher;

    @Autowired
    public TelegramBotController(@Value("${bot.token}") String botToken,
                                 @Value("${bot.username}") String botUsername,
                                 UpdateDispatcher updateDispatcher) {
        super(botToken);
        this.botUsername = botUsername;
        this.updateDispatcher = updateDispatcher;
    }

    @Override
    public void onUpdateReceived(Update update) {
        SendMessage response = updateDispatcher.processUpdate(update);
        if (response != null) {
            sendAnswerMessage(response);
        }
    }

    public void sendAnswerMessage(SendMessage message) {
        if (message != null) {
            try {
                log.debug("Отправка SendMessage: chatId={}, text={}", message.getChatId(), message.getText());
                execute(message);
            } catch (TelegramApiException e) {
                log.error("Ошибка отправки сообщения: {}", message, e);
            }
        }
    }

    public void sendDeleteMessage(DeleteMessage deleteMessage) {
        if (deleteMessage != null) {
            try {
                log.debug("Удаление сообщения: chatId={}, messageId={}", deleteMessage.getChatId(), deleteMessage.getMessageId());
                execute(deleteMessage);
            } catch (TelegramApiException e) {
                log.error("Ошибка удаления: {}", deleteMessage, e);
            }
        }
    }

    public void sendEditMessageReplyMarkup(EditMessageReplyMarkupRequest request) {
        if (request != null) {
            try {
                EditMessageReplyMarkup edit = new EditMessageReplyMarkup();
                edit.setChatId(request.getChatId());
                edit.setMessageId(request.getMessageId());
                edit.setReplyMarkup(null);
                log.debug("Редактирование сообщения (удаление клавиатуры): chatId={}, messageId={}", request.getChatId(), request.getMessageId());
                execute(edit);
            } catch (TelegramApiException e) {
                log.error("Ошибка редактирования: {}", request, e);
            }
        }
    }

    public void sendAnswerCallbackQuery(String callbackId, String text) {
        if (callbackId == null) return;
        AnswerCallbackQuery answer = new AnswerCallbackQuery(callbackId);
        if (text != null) {
            answer.setText(text);
        }
        answer.setCacheTime(0); // не кэшировать
        try {
            execute(answer);
            log.debug("Отправлен AnswerCallbackQuery для id={}", callbackId);
        } catch (TelegramApiException e) {
            log.error("Ошибка ответа на callback id={}", callbackId, e);
        }
    }

    @Override
    public String getBotUsername() {
        return this.botUsername;
    }
}
