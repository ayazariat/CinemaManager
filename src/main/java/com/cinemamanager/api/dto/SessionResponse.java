package com.cinemamanager.api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record SessionResponse(Long id, MovieSummary movie, RoomSummary room,
                              LocalDateTime dateTime, String format, LocalDateTime endDateTime) {
    public record MovieSummary(Long id, String title, int duration, String genre, String ageRating, LocalDate releaseDate) { }
    public record RoomSummary(Long id, String name, int capacity) { }
}
