package ru.quperino.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SolutionCheckRequest {
    private Long taskId;
    private String taskText;
    private String userSolution;
    private Long chatId;
    private Long userId;
    private Integer taskMessageId;
}
