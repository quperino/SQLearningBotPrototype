package ru.quperino.services;

import org.telegram.telegrambots.meta.api.objects.CallbackQuery;

public interface CallbackQueryProcessor {
    void processCallback(CallbackQuery callbackQuery);
}
