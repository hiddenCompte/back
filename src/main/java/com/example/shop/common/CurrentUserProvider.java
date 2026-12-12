
package com.example.shop.common;

import com.example.auth.user.User;
import com.example.auth.user.UserRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Retrouve l'id de l'utilisateur connecté.
 * Hypothèse : le nom de l'authentification est soit l'UUID de l'utilisateur,
 * soit son email. Adaptez si votre JWT stocke autre chose.
 */
@Component
public class CurrentUserProvider {

    private final UserRepository userRepository;

    public CurrentUserProvider(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UUID requireUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new AuthenticationCredentialsNotFoundException("Non authentifié.");
        }
        String name = auth.getName();
        try {
            return UUID.fromString(name);
        } catch (IllegalArgumentException notAUuid) {
            return userRepository.findByEmail(name)
                    .map(User::getId)
                    .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Utilisateur introuvable."));
        }
    }
}
