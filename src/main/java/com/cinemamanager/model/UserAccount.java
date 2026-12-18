package com.cinemamanager.model;

import jakarta.persistence.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

@Entity
@Table(name = "user_accounts", uniqueConstraints = @UniqueConstraint(name = "uk_user_accounts_email", columnNames = "email"))
public class UserAccount implements UserDetails {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 180) private String email;
    @Column(nullable = false, length = 100) private String name;
    @Column(name = "password_hash", nullable = false, length = 100) private String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private AccountRole role;
    @Column(name = "enabled") private Boolean enabled = Boolean.TRUE;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected UserAccount() { }
    public UserAccount(String email, String name, String passwordHash, AccountRole role) {
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.name = name.trim();
        this.passwordHash = passwordHash;
        this.role = role;
        this.enabled = Boolean.TRUE;
        this.createdAt = Instant.now();
    }
    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getName() { return name; }
    public AccountRole getRole() { return role; }
    public Instant getCreatedAt() { return createdAt; }
    public void rename(String value) {
        if (value == null || value.isBlank() || value.trim().length() > 100) throw new IllegalArgumentException("Le nom doit contenir entre 1 et 100 caractères.");
        this.name = value.trim();
    }
    public void changeEmail(String value) {
        if (value == null || !value.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") || value.trim().length() > 180)
            throw new IllegalArgumentException("L'adresse e-mail est invalide.");
        this.email = value.trim().toLowerCase(Locale.ROOT);
    }
    public void changeRole(AccountRole value) {
        if (value == null) throw new IllegalArgumentException("Le rôle est obligatoire.");
        this.role = value;
    }
    public void changePassword(String passwordHash) {
        if (passwordHash == null || passwordHash.isBlank()) throw new IllegalArgumentException("Le mot de passe est obligatoire.");
        this.passwordHash = passwordHash;
    }
    public void setEnabled(boolean value) { this.enabled = value; }
    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return List.of(new SimpleGrantedAuthority("ROLE_" + role.name())); }
    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return email; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return enabled == null || enabled; }
}
