package com.cinemamanager.api.dto;

import com.cinemamanager.model.AccountRole;

public record AuthResponse(String token, UserProfile user) {
    public record UserProfile(Long id, String email, String name, AccountRole role) { }
}
