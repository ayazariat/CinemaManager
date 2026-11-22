package com.cinemamanager.factory;

import com.cinemamanager.model.Movie;
import com.cinemamanager.model.Room;
import com.cinemamanager.model.Session;
import com.cinemamanager.model.SessionFormat;
import com.cinemamanager.model.ThreeDSession;
import com.cinemamanager.model.VFSession;
import com.cinemamanager.model.VOSession;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

/** Centralise le choix et l'instanciation du type concret de séance. */
public final class SessionFactory {
    private static final AtomicLong NEXT_ID = new AtomicLong(1);

    private SessionFactory() { }

    /** Crée une séance avec un identifiant séquentiel en mémoire. */
    public static Session createSession(String format, Movie movie, Room room, LocalDateTime dateTime) {
        return createSession(NEXT_ID.getAndIncrement(), format, movie, room, dateTime);
    }

    /** Variante permettant au code interne de fournir explicitement un identifiant. */
    public static Session createSession(Long id, String format, Movie movie, Room room, LocalDateTime dateTime) {
        Objects.requireNonNull(id, "L'identifiant de la séance est obligatoire.");
        Objects.requireNonNull(movie, "Le film est obligatoire.");
        Objects.requireNonNull(room, "La salle est obligatoire.");
        Objects.requireNonNull(dateTime, "La date et l'heure sont obligatoires.");
        SessionFormat sessionFormat = parseFormat(format);
        return switch (sessionFormat) {
            case VF -> new VFSession(id, movie, room, dateTime);
            case VO -> new VOSession(id, movie, room, dateTime);
            case THREE_D -> new ThreeDSession(id, movie, room, dateTime);
        };
    }

    private static SessionFormat parseFormat(String format) {
        if (format == null || format.isBlank()) {
            throw new IllegalArgumentException("Le format doit être VF, VO ou 3D.");
        }
        return switch (format.trim().toUpperCase(Locale.ROOT)) {
            case "VF" -> SessionFormat.VF;
            case "VO" -> SessionFormat.VO;
            case "3D", "THREE_D" -> SessionFormat.THREE_D;
            default -> throw new IllegalArgumentException("Format de séance inconnu : " + format);
        };
    }
}
