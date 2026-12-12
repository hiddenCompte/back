package com.example.auth.user;

import java.util.Locale;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class LoginAttemptListener {
    private final UserRepository users;

    public LoginAttemptListener(UserRepository users) { this.users = users; }

    @EventListener
    @Transactional
    public void onFailure(AuthenticationFailureBadCredentialsEvent e) {
        users.findForUpdate(normalize(e.getAuthentication().getName())).ifPresent(User::loginFailed);
    }

    @EventListener
    @Transactional
    public void onSuccess(AuthenticationSuccessEvent e) {
        users.findForUpdate(normalize(e.getAuthentication().getName())).ifPresent(User::loginSucceeded);
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
