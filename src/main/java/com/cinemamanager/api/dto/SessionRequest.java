package com.cinemamanager.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDateTime;

public record SessionRequest(
        @NotNull Long movieId,
        @NotNull Long roomId,
        @NotNull LocalDateTime dateTime,
        @NotBlank @Pattern(regexp = "(?i:VF|VO|3D|THREE_D)", message = "Le format doit être VF, VO ou 3D.") String format) { }
