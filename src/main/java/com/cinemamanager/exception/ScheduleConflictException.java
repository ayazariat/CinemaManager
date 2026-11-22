package com.cinemamanager.exception;

/** Levée lorsqu'une séance entre en conflit avec une séance de la même salle. */
public class ScheduleConflictException extends RuntimeException {
    public ScheduleConflictException(String message) { super(message); }
}
