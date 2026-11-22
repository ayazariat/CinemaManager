package com.cinemamanager.model;

import java.time.LocalDateTime;

/** Séance diffusée en trois dimensions. */
public final class ThreeDSession extends Session {
    public ThreeDSession(Long id, Movie movie, Room room, LocalDateTime dateTime) {
        super(id, movie, room, dateTime, SessionFormat.THREE_D);
    }
}
