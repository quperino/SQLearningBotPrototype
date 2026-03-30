package ru.quperino.entities;

import jakarta.persistence.*;
import lombok.*;
import ru.quperino.entities.enums.SolutionStatus;

import java.time.LocalDateTime;

@Entity
@Table(name = "user_task_solutions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserTaskSolution {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne
    @JoinColumn(name = "user_id")
    private ApplicationUser user;
    @ManyToOne
    @JoinColumn(name = "task_id")
    private Task task;
    @Enumerated(EnumType.STRING)
    private SolutionStatus status;
    @Column(columnDefinition = "TEXT")
    private String aiFeedback;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
}
