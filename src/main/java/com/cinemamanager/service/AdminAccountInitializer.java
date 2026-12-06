package com.cinemamanager.service;

import com.cinemamanager.model.AccountRole;
import com.cinemamanager.model.UserAccount;
import com.cinemamanager.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminAccountInitializer implements ApplicationRunner {
    private final UserAccountRepository users;
    private final PasswordEncoder passwords;
    private final String email;
    private final String password;

    public AdminAccountInitializer(UserAccountRepository users, PasswordEncoder passwords,
                                   @Value("${cinema.admin.email:}") String email,
                                   @Value("${cinema.admin.password:}") String password) {
        this.users = users; this.passwords = passwords; this.email = email; this.password = password;
    }

    @Override @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() && password.isBlank()) return;
        if (email.isBlank() || password.length() < 12)
            throw new IllegalStateException("Configurez CINEMA_ADMIN_EMAIL et un CINEMA_ADMIN_PASSWORD d'au moins 12 caractères.");
        users.findByEmailIgnoreCase(email).ifPresentOrElse(existing -> {
            if (existing.getRole() != AccountRole.ADMIN) throw new IllegalStateException("L'adresse configurée pour l'administrateur est déjà un compte client.");
        }, () -> users.save(new UserAccount(email, "Administrateur", passwords.encode(password), AccountRole.ADMIN)));
    }
}
