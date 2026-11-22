package com.cinemamanager;

import com.cinemamanager.exception.EntityNotFoundException;
import com.cinemamanager.exception.ScheduleConflictException;
import com.cinemamanager.factory.SessionFactory;
import com.cinemamanager.model.Movie;
import com.cinemamanager.model.Room;
import com.cinemamanager.model.Session;
import com.cinemamanager.model.SessionFormat;
import com.cinemamanager.model.ThreeDSession;
import com.cinemamanager.model.VFSession;
import com.cinemamanager.model.VOSession;
import com.cinemamanager.repository.MovieRepository;
import com.cinemamanager.repository.RoomRepository;
import com.cinemamanager.repository.SessionRepository;
import com.cinemamanager.service.MovieService;
import com.cinemamanager.service.SessionService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CinemaManagerTest {
    private Movie sampleMovie(Long id, int duration) {
        return new Movie(id, "Interstellar", "Christopher Nolan", duration,
                "Science-fiction", "Tous publics", LocalDate.of(2014, 11, 5));
    }

    private Room sampleRoom(Long id) {
        return new Room(id, "Salle " + id, 10, 12);
    }

    @Test
    void createsMovieWithItsValues() {
        Movie movie = sampleMovie(1L, 169);

        assertEquals("Interstellar", movie.getTitle());
        assertEquals(169, movie.getDuration());
        assertEquals(LocalDate.of(2014, 11, 5), movie.getReleaseDate());
    }

    @Test
    void addsAndDeletesMovie() {
        MovieRepository repository = new MovieRepository();
        MovieService service = new MovieService(repository);
        Movie movie = sampleMovie(1L, 169);

        service.add(movie);
        assertEquals(movie, service.findById(1L));
        service.delete(1L);
        assertEquals(0, service.findAll().size());
    }

    @Test
    void createsRoomAndCalculatesCapacity() {
        Room room = sampleRoom(1L);

        assertEquals(120, room.getCapacity());
    }

    @Test
    void factoryCreatesAllSessionFormats() {
        Movie movie = sampleMovie(1L, 100);
        Room room = sampleRoom(1L);
        LocalDateTime start = LocalDateTime.of(2026, 11, 22, 18, 0);

        Session vf = SessionFactory.createSession("VF", movie, room, start);
        Session vo = SessionFactory.createSession("VO", movie, room, start);
        Session threeD = SessionFactory.createSession("3D", movie, room, start);

        assertInstanceOf(VFSession.class, vf);
        assertInstanceOf(VOSession.class, vo);
        assertInstanceOf(ThreeDSession.class, threeD);
        assertEquals(SessionFormat.THREE_D, threeD.getFormat());
    }

    @Test
    void refusesOverlappingSessionsInSameRoom() {
        MovieRepository movies = new MovieRepository();
        RoomRepository rooms = new RoomRepository();
        SessionService service = new SessionService(movies, rooms, new SessionRepository());
        Movie movie = sampleMovie(1L, 120);
        Room room = sampleRoom(1L);
        movies.save(movie);
        rooms.save(room);
        LocalDateTime start = LocalDateTime.of(2026, 11, 22, 18, 0);
        service.schedule("VF", movie, room, start);

        assertThrows(ScheduleConflictException.class,
                () -> service.schedule("VO", movie, room, start.plusMinutes(120)));
    }

    @Test
    void acceptsSessionsWhenFirstOccupancyHasEnded() {
        MovieRepository movies = new MovieRepository();
        RoomRepository rooms = new RoomRepository();
        SessionService service = new SessionService(movies, rooms, new SessionRepository());
        Movie movie = sampleMovie(1L, 120);
        Room room = sampleRoom(1L);
        movies.save(movie);
        rooms.save(room);
        LocalDateTime start = LocalDateTime.of(2026, 11, 22, 18, 0);

        service.schedule("VF", movie, room, start);
        service.schedule("VO", movie, room, start.plusMinutes(135));

        assertEquals(2, service.findAll().size());
    }

    @Test
    void refusesSchedulingWhenMovieDoesNotExist() {
        RoomRepository rooms = new RoomRepository();
        Room room = sampleRoom(1L);
        rooms.save(room);
        SessionService service = new SessionService(new MovieRepository(), rooms, new SessionRepository());

        assertThrows(EntityNotFoundException.class, () -> service.schedule("VF", sampleMovie(99L, 100), room,
                LocalDateTime.of(2026, 11, 22, 18, 0)));
    }

    @Test
    void refusesSchedulingWhenRoomDoesNotExist() {
        MovieRepository movies = new MovieRepository();
        Movie movie = sampleMovie(1L, 100);
        movies.save(movie);
        SessionService service = new SessionService(movies, new RoomRepository(), new SessionRepository());

        assertThrows(EntityNotFoundException.class, () -> service.schedule("VF", movie, sampleRoom(99L),
                LocalDateTime.of(2026, 11, 22, 18, 0)));
    }
}
