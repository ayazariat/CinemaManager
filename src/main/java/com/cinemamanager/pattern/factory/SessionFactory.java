package com.cinemamanager.pattern.factory;

import com.cinemamanager.model.*;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;

public abstract class SessionFactory {
    public abstract FormatSeance getFormat();
    protected abstract Session buildSeance(Movie movie, Room room, LocalDateTime dateTime);
    public final Session createSession(Movie movie, Room room, LocalDateTime dateTime) {
        Objects.requireNonNull(movie, "Le film est obligatoire.");
        Objects.requireNonNull(room, "La salle est obligatoire.");
        Objects.requireNonNull(dateTime, "La date et l'heure sont obligatoires.");
        return buildSeance(movie, room, dateTime);
    }
    public static FormatSeance parseFormat(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Le format doit être VF, VO ou 3D.");
        return switch (value.trim().toUpperCase(Locale.ROOT)) {
            case "VF" -> FormatSeance.VF;
            case "VO" -> FormatSeance.VO;
            case "3D", "THREE_D", "FORMAT_3D" -> FormatSeance.FORMAT_3D;
            default -> throw new IllegalArgumentException("Format de séance inconnu : " + value);
        };
    }
}
