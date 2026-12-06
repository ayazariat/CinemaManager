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

/** Creates the optional local demo client when credentials are configured. */
@Component
public class DemoClientAccountInitializer implements ApplicationRunner {
    private final UserAccountRepository users;
    private final PasswordEncoder passwords;
    private final String email;
    private final String password;

    public DemoClientAccountInitializer(UserAccountRepository users, PasswordEncoder passwords,
                                        @Value("${cinema.demo-client.email:}") String email,
                                        @Value("${cinema.demo-client.password:}") String password) {
        this.users = users;
        this.passwords = passwords;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() && password.isBlank()) return;
        if (email.isBlank() || password.length() < 12)
            throw new IllegalStateException("Configurez CINEMA_DEMO_CLIENT_EMAIL et un CINEMA_DEMO_CLIENT_PASSWORD d'au moins 12 caractères.");

        users.findByEmailIgnoreCase(email).ifPresentOrElse(existing -> {
            if (existing.getRole() != AccountRole.CLIENT)
                throw new IllegalStateException("L'adresse configurée pour le compte client est déjà un compte administrateur.");
        }, () -> users.save(new UserAccount(email, "Client de démonstration", passwords.encode(password), AccountRole.CLIENT)));
    }
}
