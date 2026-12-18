package com.cinemamanager.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record MovieRequest(
        @NotBlank @Size(max = 120) String title,
        @NotBlank @Size(max = 100) String director,
        @Positive int duration,
        @NotBlank @Size(max = 60) String genre,
        @NotBlank @Size(max = 40) String ageRating,
        @NotNull LocalDate releaseDate,
        @Size(max = 2000) String description,
        @Size(max = 500) String posterUrl,
        @Size(max = 500) String trailerUrl) { }
