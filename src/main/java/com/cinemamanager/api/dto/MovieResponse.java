package com.cinemamanager.api.dto;

import java.time.LocalDate;

public record MovieResponse(Long id, String title, String director, int duration,
                            String genre, String ageRating, LocalDate releaseDate,
                            String description, String posterUrl, String trailerUrl) { }
