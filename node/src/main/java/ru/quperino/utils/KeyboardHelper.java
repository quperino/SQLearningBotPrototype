package ru.quperino.utils;

import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import ru.quperino.entities.Task;

import java.util.ArrayList;
import java.util.List;

public class KeyboardHelper {
    public static InlineKeyboardMarkup createTasksKeyboard(List<Task> tasks) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();
        for (Task task : tasks) {
            InlineKeyboardButton button = new InlineKeyboardButton();
            button.setText(task.getTitle());
            button.setCallbackData("task_" + task.getId());
            rows.add(List.of(button));
        }
        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        markup.setKeyboard(rows);
        return markup;
    }

    public static InlineKeyboardMarkup createBackToTasksButton() {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();
        InlineKeyboardButton button = new InlineKeyboardButton();
        button.setText("Вернуться к списку задач");
        button.setCallbackData("back_to_tasks");
        rows.add(List.of(button));
        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        markup.setKeyboard(rows);
        return markup;
    }
}
