package com.cinemamanager.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record RoomRequest(
        @NotBlank @Size(max = 80) String name,
        @Positive int numberOfRows,
        @Positive int seatsPerRow) { }
