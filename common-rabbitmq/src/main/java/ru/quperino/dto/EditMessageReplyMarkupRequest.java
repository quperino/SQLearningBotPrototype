package ru.quperino.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EditMessageReplyMarkupRequest {
    private String chatId;
    private Integer messageId;
}