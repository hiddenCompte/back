package com.example.auth.auth;

import com.example.auth.auth.Dtos.*;
import com.example.auth.user.User;
import com.example.auth.user.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final SecurityContextRepository contextRepo;

    public AuthController(UserRepository users, PasswordEncoder encoder,
                          AuthenticationManager authManager, SecurityContextRepository contextRepo) {
        this.users = users;
        this.encoder = encoder;
        this.authManager = authManager;
        this.contextRepo = contextRepo;
    }

    @GetMapping("/csrf")
    public void csrf(CsrfToken token) {
        token.getToken(); // force l'ecriture du cookie XSRF-TOKEN
    }

    /** Meme reponse si l'email existe deja, pour ne pas reveler les comptes. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void register(@Valid @RequestBody RegisterRequest body) {
        String email = body.email().trim().toLowerCase(Locale.ROOT);
        String hash = encoder.encode(body.password());
        if (!users.existsByEmail(email)) {
            try {
                users.saveAndFlush(new User(email, hash));
            } catch (DataIntegrityViolationException ignored) {
                // inscription concurrente du meme email
            }
        }
    }

    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest body,
                              HttpServletRequest request, HttpServletResponse response) {
        Authentication auth;
        try {
            auth = authManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(body.email(), body.password()));
        } catch (AuthenticationException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides");
        }
        // Protection contre la fixation de session
        if (request.getSession(false) != null) {
            request.changeSessionId();
        } else {
            request.getSession(true);
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        contextRepo.saveContext(context, request, response);
        return new UserResponse(auth.getName());
    }

    @GetMapping("/me")
    public UserResponse me(Authentication auth) {
        return new UserResponse(auth.getName());
    }
}
