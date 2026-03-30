package ru.quperino.services;

import org.telegram.telegrambots.meta.api.objects.User;
import ru.quperino.entities.ApplicationUser;
import ru.quperino.entities.enums.UserStateEnum;

public interface UserService {
    ApplicationUser findOrCreateUser(User telegramUser);

    ApplicationUser updateUserState(ApplicationUser user, UserStateEnum state);

    boolean isEmailValid(String email);

    ApplicationUser registerEmail(ApplicationUser user, String email);

    ApplicationUser findOrCreateUserById(Long userId);

    void clearUserSession(ApplicationUser user);

    void resetUserData(ApplicationUser user);
}
