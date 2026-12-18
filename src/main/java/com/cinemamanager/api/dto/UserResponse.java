package com.cinemamanager.api.dto;

import com.cinemamanager.model.AccountRole;
import java.time.Instant;

public record UserResponse(Long id, String email, String name, AccountRole role, boolean enabled,
                           Instant createdAt, long reservations) { }
