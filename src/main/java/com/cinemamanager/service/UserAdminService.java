package com.cinemamanager.service;

import com.cinemamanager.api.dto.UserResponse;
import com.cinemamanager.api.dto.UserWriteRequest;
import com.cinemamanager.exception.EntityNotFoundException;
import com.cinemamanager.model.AccountRole;
import com.cinemamanager.model.UserAccount;
import com.cinemamanager.repository.ReservationRepository;
import com.cinemamanager.repository.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class UserAdminService {
    private final UserAccountRepository users;
    private final ReservationRepository reservations;
    private final PasswordEncoder passwords;

    public UserAdminService(UserAccountRepository users, ReservationRepository reservations, PasswordEncoder passwords) {
        this.users = users;
        this.reservations = reservations;
        this.passwords = passwords;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> lister(String recherche, AccountRole role) {
        String term = recherche == null ? "" : recherche.trim().toLowerCase(Locale.ROOT);
        return users.findAll().stream()
                .filter(user -> role == null || user.getRole() == role)
                .filter(user -> term.isEmpty() || user.getName().toLowerCase(Locale.ROOT).contains(term)
                        || user.getEmail().toLowerCase(Locale.ROOT).contains(term))
                .sorted(Comparator.comparing(UserAccount::getName, String.CASE_INSENSITIVE_ORDER))
                .map(this::vue)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse trouver(Long id) { return vue(charger(id)); }

    public UserResponse creer(UserWriteRequest request) {
        verifierMotDePasse(request.password(), true);
        if (users.existsByEmailIgnoreCase(request.email().trim()))
            throw new IllegalArgumentException("Cette adresse e-mail possède déjà un compte.");
        UserAccount user = new UserAccount(request.email(), request.name(), passwords.encode(request.password()), request.role());
        user.setEnabled(Boolean.TRUE.equals(request.enabled()));
        return vue(users.save(user));
    }

    public UserResponse modifier(Long id, UserWriteRequest request, String acteurEmail) {
        UserAccount user = charger(id);
        if (users.existsByEmailIgnoreCase(request.email().trim())
                && !user.getEmail().equalsIgnoreCase(request.email().trim()))
            throw new IllegalArgumentException("Cette adresse e-mail possède déjà un compte.");
        boolean resteAdminActif = request.role() == AccountRole.ADMIN && Boolean.TRUE.equals(request.enabled());
        garderUnAdministrateur(user, resteAdminActif);
        if (acteurEmail != null && user.getEmail().equalsIgnoreCase(acteurEmail) && !resteAdminActif)
            throw new IllegalArgumentException("Vous ne pouvez pas retirer ou désactiver votre propre accès administrateur.");
        user.rename(request.name());
        user.changeEmail(request.email());
        user.changeRole(request.role());
        user.setEnabled(Boolean.TRUE.equals(request.enabled()));
        if (request.password() != null && !request.password().isBlank()) {
            verifierMotDePasse(request.password(), true);
            user.changePassword(passwords.encode(request.password()));
        }
        return vue(users.save(user));
    }

    public void supprimer(Long id, String acteurEmail) {
        UserAccount user = charger(id);
        if (acteurEmail != null && user.getEmail().equalsIgnoreCase(acteurEmail))
            throw new IllegalArgumentException("Vous ne pouvez pas supprimer votre propre compte.");
        garderUnAdministrateur(user, false);
        users.delete(user);
    }

    private void garderUnAdministrateur(UserAccount user, boolean resteraAdministrateurActif) {
        boolean estAdminActif = user.getRole() == AccountRole.ADMIN && user.isEnabled();
        if (estAdminActif && !resteraAdministrateurActif && users.countActiveByRole(AccountRole.ADMIN) <= 1)
            throw new IllegalArgumentException("Le cinéma doit conserver au moins un administrateur actif.");
    }

    private void verifierMotDePasse(String password, boolean obligatoire) {
        if (password == null || password.isBlank()) {
            if (obligatoire) throw new IllegalArgumentException("Le mot de passe est obligatoire (10 caractères minimum).");
            return;
        }
        if (password.length() < 10 || password.length() > 72)
            throw new IllegalArgumentException("Le mot de passe doit contenir entre 10 et 72 caractères.");
        if (password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("Le mot de passe dépasse la limite sûre de 72 octets.");
    }

    private UserAccount charger(Long id) {
        return users.findById(id).orElseThrow(() -> new EntityNotFoundException("Utilisateur introuvable : " + id));
    }

    private UserResponse vue(UserAccount user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getName(), user.getRole(), user.isEnabled(),
                user.getCreatedAt(), reservations.countByClientEmail(user.getEmail()));
    }
}
