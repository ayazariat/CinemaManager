package com.cinemamanager.exception;

/** Levée lorsqu'un film, une salle ou une séance demandée est introuvable. */
public class EntityNotFoundException extends RuntimeException {
    public EntityNotFoundException(String message) { super(message); }
}
