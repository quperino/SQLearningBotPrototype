package ru.quperino.services;

import org.telegram.telegrambots.meta.api.objects.Message;
import ru.quperino.entities.ApplicationUser;

public interface MessageService {
    void saveUserMessage(ApplicationUser user, Message message);

    void saveBotMessage(ApplicationUser user, String text);
}
