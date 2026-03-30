package ru.quperino.services;

public interface DispatcherUpdateProducer {
    void produce(String rabbitQueue, Object data);
}
