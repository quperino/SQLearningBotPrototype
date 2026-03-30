package ru.quperino.services;

public interface NodeAnswerConsumer {
    void consumeTextMessagesUpdates(String jsonUpdate);
}
