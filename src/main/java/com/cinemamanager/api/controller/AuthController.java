package com.cinemamanager.api.controller;

import com.cinemamanager.api.dto.AuthResponse;
import com.cinemamanager.api.dto.LoginRequest;
import com.cinemamanager.api.dto.RegisterRequest;
import com.cinemamanager.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) { return auth.register(request); }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) { return auth.login(request); }

    @GetMapping("/me")
    public AuthResponse.UserProfile me(@AuthenticationPrincipal Jwt jwt) { return auth.profile(jwt.getSubject()); }
}
