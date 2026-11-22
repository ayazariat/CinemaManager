package com.cinemamanager.service;

import com.cinemamanager.exception.EntityNotFoundException;
import com.cinemamanager.exception.ScheduleConflictException;
import com.cinemamanager.factory.SessionFactory;
import com.cinemamanager.model.Movie;
import com.cinemamanager.model.Room;
import com.cinemamanager.model.Session;
import com.cinemamanager.repository.MovieRepository;
import com.cinemamanager.repository.RoomRepository;
import com.cinemamanager.repository.SessionRepository;

import java.util.List;
import java.time.LocalDateTime;
import java.time.LocalDate;

/** Règles métier de programmation et de consultation des séances. */
public class SessionService {
    private final MovieRepository movies;
    private final RoomRepository rooms;
    private final SessionRepository sessions;

    public SessionService(MovieRepository movies, RoomRepository rooms, SessionRepository sessions) {
        if (movies == null || rooms == null || sessions == null) {
            throw new IllegalArgumentException("Les repositories des films, salles et séances sont obligatoires.");
        }
        this.movies = movies;
        this.rooms = rooms;
        this.sessions = sessions;
    }

    public Session schedule(Session session) {
        if (session == null) throw new IllegalArgumentException("La séance est obligatoire.");
        Movie storedMovie = movies.findById(session.getMovie().getId()).orElseThrow(
                () -> new EntityNotFoundException("Film introuvable : " + session.getMovie().getId()));
        Room storedRoom = rooms.findById(session.getRoom().getId()).orElseThrow(
                () -> new EntityNotFoundException("Salle introuvable : " + session.getRoom().getId()));
        if (sessions.existsById(session.getId())) {
            throw new IllegalArgumentException("Une séance utilise déjà cet identifiant.");
        }

        // Rebuild with repository-owned objects so caller-supplied details cannot bypass stored data.
        Session validatedSession = SessionFactory.createSession(session.getId(), session.getFormat().name(),
                storedMovie, storedRoom, session.getDateTime());

        boolean overlaps = sessions.findAll().stream()
                .filter(existing -> existing.getRoom().getId().equals(storedRoom.getId()))
                .anyMatch(existing -> validatedSession.getDateTime().isBefore(existing.getEndDateTime())
                        && existing.getDateTime().isBefore(validatedSession.getEndDateTime()));
        if (overlaps) {
            throw new ScheduleConflictException("La salle " + storedRoom.getName()
                    + " est déjà occupée sur cette période.");
        }
        return sessions.save(validatedSession);
    }

    /** Vérifie les références avant de demander à la factory de construire la séance. */
    public Session schedule(String format, Movie movie, Room room, LocalDateTime dateTime) {
        if (movie == null || !movies.existsById(movie.getId())) {
            throw new EntityNotFoundException("Film introuvable : " + (movie == null ? "null" : movie.getId()));
        }
        if (room == null || !rooms.existsById(room.getId())) {
            throw new EntityNotFoundException("Salle introuvable : " + (room == null ? "null" : room.getId()));
        }
        return schedule(SessionFactory.createSession(format, movie, room, dateTime));
    }

    public List<Session> findAll() { return sessions.findAll(); }

    public List<Session> findByMovieId(Long movieId) {
        return sessions.findAll().stream()
                .filter(session -> session.getMovie().getId().equals(movieId))
                .toList();
    }

    public List<Session> findByRoomId(Long roomId) {
        return sessions.findAll().stream()
                .filter(session -> session.getRoom().getId().equals(roomId))
                .toList();
    }

    public List<Session> findByDate(LocalDate date) {
        return sessions.findAll().stream()
                .filter(session -> session.getDateTime().toLocalDate().equals(date))
                .toList();
    }

    public Session findById(Long id) {
        return sessions.findById(id).orElseThrow(() -> new EntityNotFoundException("Séance introuvable : " + id));
    }
}
