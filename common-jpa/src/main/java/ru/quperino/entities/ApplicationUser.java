package ru.quperino.entities;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import ru.quperino.entities.enums.UserStateEnum;

import java.time.LocalDateTime;

@Entity
@Table(name = "application_user")
@Getter
@Setter
@EqualsAndHashCode(exclude = "id")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApplicationUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String telegramUserId;
    @CreationTimestamp
    private LocalDateTime firstLoginDate;
    private String firstName;
    private String lastName;
    private String username;
    @Column(unique = true)
    private String email;
    private boolean isActive;
    @Enumerated(EnumType.STRING)
    private UserStateEnum userState;
}
