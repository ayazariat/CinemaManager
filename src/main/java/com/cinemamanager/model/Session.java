package com.cinemamanager.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

/** Données communes d'une séance, spécialisée par format à l'étape Factory. */
public abstract class Session {
    public static final int INTERMISSION_MINUTES = 15;

    private Long id;
    private final Movie movie;
    private final Room room;
    private LocalDateTime dateTime;
    private final SessionFormat format;

    protected Session(Long id, Movie movie, Room room, LocalDateTime dateTime, SessionFormat format) {
        this.id = Objects.requireNonNull(id, "L'identifiant de la séance est obligatoire.");
        this.movie = Objects.requireNonNull(movie, "Le film est obligatoire.");
        this.room = Objects.requireNonNull(room, "La salle est obligatoire.");
        this.format = Objects.requireNonNull(format, "Le format est obligatoire.");
        setDateTime(dateTime);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = Objects.requireNonNull(id, "L'identifiant de la séance est obligatoire."); }
    public Movie getMovie() { return movie; }
    public Room getRoom() { return room; }
    public LocalDateTime getDateTime() { return dateTime; }
    public void setDateTime(LocalDateTime dateTime) { this.dateTime = Objects.requireNonNull(dateTime, "La date et l'heure sont obligatoires."); }
    public SessionFormat getFormat() { return format; }
    public Duration getOccupancyDuration() {
        return Duration.ofMinutes((long) movie.getDuration() + INTERMISSION_MINUTES);
    }
    public LocalDateTime getEndDateTime() { return dateTime.plus(getOccupancyDuration()); }
}
