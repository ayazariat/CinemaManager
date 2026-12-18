package com.cinemamanager.service;

import com.cinemamanager.api.dto.AuthResponse;
import com.cinemamanager.api.dto.LoginRequest;
import com.cinemamanager.api.dto.RegisterRequest;
import com.cinemamanager.model.AccountRole;
import com.cinemamanager.model.UserAccount;
import com.cinemamanager.repository.UserAccountRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class AuthService {
    private final UserAccountRepository users;
    private final PasswordEncoder passwords;
    private final AuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;

    public AuthService(UserAccountRepository users, PasswordEncoder passwords,
                       AuthenticationManager authenticationManager, JwtEncoder jwtEncoder) {
        this.users = users; this.passwords = passwords; this.authenticationManager = authenticationManager; this.jwtEncoder = jwtEncoder;
    }

    @Transactional(readOnly = true)
    public UserAccount loadUserByUsername(String email) {
        return users.findByEmailIgnoreCase(email).orElseThrow(() -> new UsernameNotFoundException("Compte introuvable."));
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim();
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("Le mot de passe dépasse la limite sûre de 72 octets.");
        if (users.existsByEmailIgnoreCase(email)) throw new IllegalArgumentException("Cette adresse e-mail possède déjà un compte.");
        UserAccount user = users.saveAndFlush(new UserAccount(email, request.name(), passwords.encode(request.password()), AccountRole.CLIENT));
        return response(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.email().trim(), request.password()));
        } catch (DisabledException exception) {
            throw new IllegalArgumentException("Ce compte est désactivé. Contactez un administrateur.");
        } catch (AuthenticationException exception) {
            throw new BadCredentialsException("Adresse e-mail ou mot de passe incorrect.");
        }
        return response(loadUserByUsername(request.email().trim()));
    }

    @Transactional(readOnly = true)
    public AuthResponse.UserProfile profile(String email) {
        return profile(loadUserByUsername(email));
    }

    private AuthResponse response(UserAccount user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("cinemamanager").subject(user.getEmail())
                .issuedAt(now).expiresAt(now.plus(8, ChronoUnit.HOURS)).claim("roles", List.of(user.getRole().name()))
                .claim("name", user.getName()).build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AuthResponse(token, profile(user));
    }

    private AuthResponse.UserProfile profile(UserAccount user) {
        return new AuthResponse.UserProfile(user.getId(), user.getEmail(), user.getName(), user.getRole());
    }
}
