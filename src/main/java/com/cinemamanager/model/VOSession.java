package com.cinemamanager.model;

import java.time.LocalDateTime;

/** Séance diffusée en version originale. */
public final class VOSession extends Session {
    public VOSession(Long id, Movie movie, Room room, LocalDateTime dateTime) {
        super(id, movie, room, dateTime, SessionFormat.VO);
    }
}
