package ru.quperino.services.implementations;

import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import ru.quperino.entities.Task;
import ru.quperino.services.TaskService;
import ru.quperino.services.TasksMenuService;
import ru.quperino.utils.KeyboardHelper;

import java.util.List;

@Service
@Log4j2
public class TasksMenuServiceImpl implements TasksMenuService {
    private final TaskService taskService;
    private final NodeUpdateProducerService updateProducer;

    @Autowired
    public TasksMenuServiceImpl(TaskService taskService, NodeUpdateProducerService updateProducer) {
        this.taskService = taskService;
        this.updateProducer = updateProducer;
    }

    @Override
    public void sendTasksMenu(Long chatId) {
        List<Task> tasks = taskService.getAllTasks();
        SendMessage sendMessage = new SendMessage();
        sendMessage.setChatId(chatId);
        if (tasks.isEmpty()) {
            sendMessage.setText("Задачи пока не добавлены. Пожалуйста, обратитесь к администратору.");
        } else {
            sendMessage.setText("Выберите задачу:");
            sendMessage.setReplyMarkup(KeyboardHelper.createTasksKeyboard(tasks));
        }
        updateProducer.producerAnswer(sendMessage);
    }
}
