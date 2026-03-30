package ru.quperino.services;

import ru.quperino.entities.Task;

import java.util.List;

public interface TaskService {
    List<Task> getAllTasks();

    Task getTaskById(Long id);
}
