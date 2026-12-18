package com.cinemamanager.api.controller;

import com.cinemamanager.api.dto.SessionRequest;
import com.cinemamanager.api.dto.SessionResponse;
import com.cinemamanager.model.Session;
import com.cinemamanager.service.MovieService;
import com.cinemamanager.service.RoomService;
import com.cinemamanager.service.SessionService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {
    private final SessionService sessions;
    private final MovieService movies;
    private final RoomService rooms;

    public SessionController(SessionService sessions, MovieService movies, RoomService rooms) {
        this.sessions = sessions;
        this.movies = movies;
        this.rooms = rooms;
    }

    @GetMapping
    public List<SessionResponse> getSessions(
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        List<Session> result = date == null ? sessions.findAll() : sessions.findByDate(date);
        return result.stream().map(this::response).toList();
    }

    @GetMapping("/{id}")
    public SessionResponse getSession(@PathVariable("id") Long id) { return response(sessions.findById(id)); }

    @GetMapping("/by-movie/{movieId}")
    public List<SessionResponse> getSessionsByMovie(@PathVariable("movieId") Long movieId) {
        movies.findById(movieId);
        return sessions.findByMovieId(movieId).stream().map(this::response).toList();
    }

    @GetMapping("/by-room/{roomId}")
    public List<SessionResponse> getSessionsByRoom(@PathVariable("roomId") Long roomId) {
        rooms.findById(roomId);
        return sessions.findByRoomId(roomId).stream().map(this::response).toList();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse createSession(@Valid @RequestBody SessionRequest request) {
        Session session = sessions.schedule(request.format(), movies.findById(request.movieId()),
                rooms.findById(request.roomId()), request.dateTime());
        return response(session);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSession(@PathVariable("id") Long id) { sessions.delete(id); }

    private SessionResponse response(Session session) {
        String format = session.getFormat() == com.cinemamanager.model.FormatSeance.FORMAT_3D
                ? "3D" : session.getFormat().name();
        return new SessionResponse(session.getId(),
                new SessionResponse.MovieSummary(session.getMovie().getId(), session.getMovie().getTitle(),
                        session.getMovie().getDuration(), session.getMovie().getGenre(), session.getMovie().getAgeRating(),
                        session.getMovie().getReleaseDate()),
                new SessionResponse.RoomSummary(session.getRoom().getId(), session.getRoom().getName(),
                        session.getRoom().getCapacity()),
                session.getDateTime(), format, session.getEndDateTime());
    }
}
