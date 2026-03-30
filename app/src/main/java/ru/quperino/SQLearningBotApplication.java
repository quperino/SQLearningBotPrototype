package ru.quperino;

import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableRabbit
@SpringBootApplication(scanBasePackages = "ru.quperino")
public class SQLearningBotApplication {
    public static void main(String[] args) {
        SpringApplication.run(SQLearningBotApplication.class, args);
    }
}
