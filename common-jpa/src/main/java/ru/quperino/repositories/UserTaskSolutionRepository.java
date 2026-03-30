package ru.quperino.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.quperino.entities.ApplicationUser;
import ru.quperino.entities.UserTaskSolution;
import ru.quperino.entities.enums.SolutionStatus;

import java.util.List;
import java.util.Optional;

public interface UserTaskSolutionRepository extends JpaRepository<UserTaskSolution, Long> {
    Optional<UserTaskSolution> findTopByUserAndStatusOrderByCreatedAtDesc(ApplicationUser user, SolutionStatus status);

    List<UserTaskSolution> findByUserAndStatus(ApplicationUser user, SolutionStatus status);

    Optional<UserTaskSolution> findByUser_IdAndTask_IdAndStatus(Long userId, Long taskId, SolutionStatus status);

    List<UserTaskSolution> findByUser(ApplicationUser user); // добавлено
}
