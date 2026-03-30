package ru.quperino.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.quperino.entities.ApplicationUser;
import ru.quperino.entities.ButtonClick;

import java.util.List;

public interface ButtonClickRepository extends JpaRepository<ButtonClick, Long> {
    List<ButtonClick> findByUser(ApplicationUser user); // добавлено
}
