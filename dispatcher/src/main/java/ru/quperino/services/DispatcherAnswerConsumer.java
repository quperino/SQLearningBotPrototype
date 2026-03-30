package ru.quperino.services;

import org.springframework.amqp.core.Message;

public interface DispatcherAnswerConsumer {
    void consume(Message message);
}
