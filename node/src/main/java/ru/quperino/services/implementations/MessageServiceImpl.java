package ru.quperino.services.implementations;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.objects.Message;
import ru.quperino.entities.ApplicationUser;
import ru.quperino.entities.BotMessage;
import ru.quperino.entities.UserMessage;
import ru.quperino.repositories.BotMessageRepository;
import ru.quperino.repositories.UserMessageRepository;
import ru.quperino.services.MessageService;

import java.time.LocalDateTime;

@Service
public class MessageServiceImpl implements MessageService {
    private final UserMessageRepository userMessageRepository;
    private final BotMessageRepository botMessageRepository;

    @Autowired
    public MessageServiceImpl(UserMessageRepository userMessageRepository, BotMessageRepository botMessageRepository) {
        this.userMessageRepository = userMessageRepository;
        this.botMessageRepository = botMessageRepository;
    }

    @Override
    public void saveUserMessage(ApplicationUser user, Message message) {
        UserMessage userMessage = UserMessage.builder()
                .user(user)
                .messageText(message.getText())
                .createdAt(LocalDateTime.now())
                .build();
        userMessageRepository.save(userMessage);
    }

    @Override
    public void saveBotMessage(ApplicationUser user, String text) {
        BotMessage botMessage = BotMessage.builder()
                .user(user)
                .messageText(text)
                .createdAt(LocalDateTime.now())
                .build();
        botMessageRepository.save(botMessage);
    }
}
