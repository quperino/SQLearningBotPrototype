package ru.quperino.services;

import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage;
import ru.quperino.dto.SolutionCheckRequest;

public interface NodeUpdateProducer {
    void producerAnswer(SendMessage sendMessage);

    void produceDeleteMessage(DeleteMessage deleteMessage);

    void produceSolutionCheck(SolutionCheckRequest request);

    void produceEditMessageReplyMarkup(String chatId, Integer messageId);
}
