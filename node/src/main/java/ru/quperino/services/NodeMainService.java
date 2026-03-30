package ru.quperino.services;

import org.telegram.telegrambots.meta.api.objects.Update;

public interface NodeMainService {
    void processTextMassage(Update update);
}
