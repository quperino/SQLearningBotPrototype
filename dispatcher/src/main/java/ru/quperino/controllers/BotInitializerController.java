package ru.quperino.controllers;

import jakarta.annotation.PostConstruct;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@Component
@Log4j2
public class BotInitializerController {
    private final TelegramBotController telegramBotController;

    @Autowired
    public BotInitializerController(TelegramBotController telegramBotController) {
        this.telegramBotController = telegramBotController;
    }

    @PostConstruct
    public void init() {
        try {
            TelegramBotsApi botsApi = new TelegramBotsApi(DefaultBotSession.class);
            botsApi.registerBot(telegramBotController);
            log.info("Бот успешно зарегистрирован");
        } catch (TelegramApiException e) {
            log.error("Ошибка регистрации бота", e);
        }
    }
}
