package com.cinemamanager.model;

import java.time.LocalDateTime;

/** Séance diffusée en version française. */
public final class VFSession extends Session {
    public VFSession(Long id, Movie movie, Room room, LocalDateTime dateTime) {
        super(id, movie, room, dateTime, SessionFormat.VF);
    }
}
