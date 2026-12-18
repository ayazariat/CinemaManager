package com.cinemamanager.service;

import com.cinemamanager.exception.EntityNotFoundException;
import com.cinemamanager.exception.ScheduleConflictException;
import com.cinemamanager.pattern.factory.SessionFactory;
import com.cinemamanager.model.FormatSeance;
import com.cinemamanager.model.Movie;
import com.cinemamanager.model.Room;
import com.cinemamanager.model.Session;
import com.cinemamanager.model.StatutReservation;
import com.cinemamanager.repository.MovieRepository;
import com.cinemamanager.repository.ReservationRepository;
import com.cinemamanager.repository.RoomRepository;
import com.cinemamanager.repository.SessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class SessionService {
    private final MovieRepository movies;
    private final RoomRepository rooms;
    private final SessionRepository sessions;
    private final ReservationRepository reservations;
    private final Map<FormatSeance, SessionFactory> factories;

    public SessionService(MovieRepository movies, RoomRepository rooms, SessionRepository sessions,
                          ReservationRepository reservations, List<SessionFactory> factories) {
        this.movies = movies; this.rooms = rooms; this.sessions = sessions; this.reservations = reservations;
        this.factories = factories.stream().collect(Collectors.toUnmodifiableMap(SessionFactory::getFormat, Function.identity()));
    }

    public Session schedule(Session session) {
        if (session == null) throw new IllegalArgumentException("La séance est obligatoire.");
        Movie storedMovie = movies.findById(session.getMovie().getId())
                .orElseThrow(() -> new EntityNotFoundException("Film introuvable : " + session.getMovie().getId()));
        if (session.getDateTime().toLocalDate().isBefore(storedMovie.getReleaseDate())) {
            throw new ScheduleConflictException("Une séance ne peut pas précéder la date de sortie du film (" + storedMovie.getReleaseDate() + ").");
        }
        Room storedRoom = rooms.findForUpdateById(session.getRoom().getId())
                .orElseThrow(() -> new EntityNotFoundException("Salle introuvable : " + session.getRoom().getId()));
        if (session.getId() != null && sessions.existsById(session.getId())) {
            throw new IllegalArgumentException("Une séance utilise déjà cet identifiant.");
        }
        SessionFactory factory = factories.get(session.getFormat());
        if (factory == null) throw new IllegalArgumentException("Aucune fabrique configurée pour le format " + session.getFormat());
        Session validated = factory.createSession(storedMovie, storedRoom, session.getDateTime());
        boolean overlap = sessions.findByRoom_Id(storedRoom.getId()).stream()
                .anyMatch(existing -> validated.getDateTime().isBefore(existing.getEndDateTime())
                        && existing.getDateTime().isBefore(validated.getEndDateTime()));
        if (overlap) throw new ScheduleConflictException("La salle " + storedRoom.getName() + " est déjà occupée sur cette période.");
        return sessions.save(validated);
    }

    public Session schedule(String format, Movie movie, Room room, LocalDateTime dateTime) {
        if (movie == null || movie.getId() == null || !movies.existsById(movie.getId())) {
            throw new EntityNotFoundException("Film introuvable : " + (movie == null ? "null" : movie.getId()));
        }
        if (room == null || room.getId() == null || !rooms.existsById(room.getId())) {
            throw new EntityNotFoundException("Salle introuvable : " + (room == null ? "null" : room.getId()));
        }
        FormatSeance parsed = SessionFactory.parseFormat(format);
        SessionFactory factory = factories.get(parsed);
        if (factory == null) throw new IllegalArgumentException("Aucune fabrique configurée pour le format " + parsed);
        return schedule(factory.createSession(movie, room, dateTime));
    }

    @Transactional(readOnly = true)
    public List<Session> findAll() { return sessions.findAll(); }
    @Transactional(readOnly = true)
    public List<Session> findByMovieId(Long movieId) { return sessions.findByMovie_Id(movieId); }
    @Transactional(readOnly = true)
    public List<Session> findByRoomId(Long roomId) { return sessions.findByRoom_Id(roomId); }
    @Transactional(readOnly = true)
    public List<Session> findByDate(LocalDate date) {
        return sessions.findByDateTimeGreaterThanEqualAndDateTimeLessThan(date.atStartOfDay(), date.plusDays(1).atStartOfDay());
    }
    @Transactional(readOnly = true)
    public Session findById(Long id) { return sessions.findById(id).orElseThrow(() -> new EntityNotFoundException("Séance introuvable : " + id)); }

    public void delete(Long id) {
        Session session = findById(id);
        if (reservations.existsBySession_IdAndStatutIn(id, List.of(StatutReservation.EN_ATTENTE, StatutReservation.CONFIRMEE)))
            throw new IllegalArgumentException("Suppression interdite : cette séance possède des réservations actives.");
        sessions.delete(session);
    }
}
