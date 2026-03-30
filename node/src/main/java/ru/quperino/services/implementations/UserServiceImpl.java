package ru.quperino.services.implementations;

import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.objects.User;
import ru.quperino.entities.*;
import ru.quperino.entities.enums.SolutionStatus;
import ru.quperino.entities.enums.UserStateEnum;
import ru.quperino.repositories.*;
import ru.quperino.services.UserService;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Service
@Log4j2
public class UserServiceImpl implements UserService {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$");

    private final ApplicationUserRepository userRepository;
    private final UserTaskSolutionRepository solutionRepository;
    private final UserMessageRepository userMessageRepository;
    private final BotMessageRepository botMessageRepository;
    private final ButtonClickRepository buttonClickRepository;

    @Autowired
    public UserServiceImpl(ApplicationUserRepository userRepository,
                           UserTaskSolutionRepository solutionRepository,
                           UserMessageRepository userMessageRepository,
                           BotMessageRepository botMessageRepository,
                           ButtonClickRepository buttonClickRepository) {
        this.userRepository = userRepository;
        this.solutionRepository = solutionRepository;
        this.userMessageRepository = userMessageRepository;
        this.botMessageRepository = botMessageRepository;
        this.buttonClickRepository = buttonClickRepository;
    }

    @Override
    public ApplicationUser findOrCreateUser(User telegramUser) {
        ApplicationUser user = userRepository.findApplicationUserByTelegramUserId(telegramUser.getId().toString());
        if (user == null) {
            user = ApplicationUser.builder()
                    .telegramUserId(telegramUser.getId().toString())
                    .username(telegramUser.getUserName())
                    .firstName(telegramUser.getFirstName())
                    .lastName(telegramUser.getLastName())
                    .isActive(true)
                    .userState(UserStateEnum.BASIC_STATE)
                    .build();
            user = userRepository.save(user);
        } else if (user.getUserState() == null) {
            user.setUserState(UserStateEnum.BASIC_STATE);
            user = userRepository.save(user);
        }
        return user;
    }

    @Override
    public ApplicationUser updateUserState(ApplicationUser user, UserStateEnum state) {
        user.setUserState(state);
        return userRepository.save(user);
    }

    @Override
    public boolean isEmailValid(String email) {
        return email != null && EMAIL_PATTERN.matcher(email).matches();
    }

    @Override
    public ApplicationUser registerEmail(ApplicationUser user, String email) {
        user.setEmail(email);
        user.setUserState(UserStateEnum.BASIC_STATE);
        return userRepository.save(user);
    }

    @Override
    public ApplicationUser findOrCreateUserById(Long userId) {
        return userRepository.findById(userId).orElse(null);
    }

    @Override
    public void clearUserSession(ApplicationUser user) {
        log.debug("Сброс сессии пользователя {}", user.getId());
        // Отменяем все активные решения (PENDING и PROCESSING)
        List<UserTaskSolution> pending = solutionRepository.findByUserAndStatus(user, SolutionStatus.PENDING);
        List<UserTaskSolution> processing = solutionRepository.findByUserAndStatus(user, SolutionStatus.PROCESSING);
        List<UserTaskSolution> allActive = new ArrayList<>();
        allActive.addAll(pending);
        allActive.addAll(processing);
        for (UserTaskSolution s : allActive) {
            s.setStatus(SolutionStatus.CANCELLED);
            solutionRepository.save(s);
        }
        // Сбрасываем состояние пользователя
        user.setUserState(UserStateEnum.BASIC_STATE);
        userRepository.save(user);
    }

    @Override
    public void resetUserData(ApplicationUser user) {
        log.debug("Полный сброс данных пользователя {}", user.getId());

        // Удаляем все решения
        List<UserTaskSolution> solutions = solutionRepository.findByUser(user);
        solutionRepository.deleteAll(solutions);

        // Удаляем все сообщения пользователя
        List<UserMessage> userMessages = userMessageRepository.findByUser(user);
        userMessageRepository.deleteAll(userMessages);

        // Удаляем все сообщения бота
        List<BotMessage> botMessages = botMessageRepository.findByUser(user);
        botMessageRepository.deleteAll(botMessages);

        // Удаляем все клики
        List<ButtonClick> clicks = buttonClickRepository.findByUser(user);
        buttonClickRepository.deleteAll(clicks);

        // Сбрасываем поля пользователя
        user.setEmail(null);
        user.setUserState(UserStateEnum.BASIC_STATE);
        userRepository.save(user);
    }
}
