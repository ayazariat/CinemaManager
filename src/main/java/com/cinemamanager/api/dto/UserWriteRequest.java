package com.cinemamanager.api.dto;

import com.cinemamanager.model.AccountRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserWriteRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 180) String email,
        @Size(max = 72) String password,
        @NotNull AccountRole role,
        @NotNull Boolean enabled) { }
