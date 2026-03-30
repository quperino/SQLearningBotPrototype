package ru.quperino.configurations;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static ru.quperino.model.RabbitQueue.*;

@Configuration
public class DispatcherRabbitMQConfiguration {
    @Bean
    public Queue textMessageQueue() {
        return new Queue(TEXT_MESSAGE_UPDATE);
    }

    @Bean
    public Queue answerMessageQueue() {
        return new Queue(ANSWER_MESSAGE);
    }

    @Bean
    public Queue callbackQueryQueue() {
        return new Queue(CALLBACK_QUERY_UPDATE);
    }

    @Bean
    public Queue editMessageReplyMarkupQueue() {
        return new Queue(EDIT_MESSAGE_REPLY_MARKUP);
    }
}
