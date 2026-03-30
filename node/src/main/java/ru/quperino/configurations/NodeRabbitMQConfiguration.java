package ru.quperino.configurations;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static ru.quperino.model.RabbitQueue.SOLUTION_CHECK_QUEUE;

@Configuration
public class NodeRabbitMQConfiguration {
    @Bean
    public Queue solutionCheckQueue() {
        return new Queue(SOLUTION_CHECK_QUEUE);
    }
}
