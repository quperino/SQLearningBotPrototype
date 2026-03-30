package ru.quperino.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.quperino.entities.ApplicationUser;
import ru.quperino.entities.BotMessage;

import java.util.List;

public interface BotMessageRepository extends JpaRepository<BotMessage, Long> {
    List<BotMessage> findByUser(ApplicationUser user); // добавлено
}
