package com.cinemamanager;

import com.cinemamanager.exception.ScheduleConflictException;
import com.cinemamanager.model.Movie;
import com.cinemamanager.model.Room;
import com.cinemamanager.model.Session;
import com.cinemamanager.repository.MovieRepository;
import com.cinemamanager.repository.RoomRepository;
import com.cinemamanager.repository.SessionRepository;
import com.cinemamanager.service.MovieService;
import com.cinemamanager.service.RoomService;
import com.cinemamanager.service.SessionService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class JpaPersistenceTest {
    @Autowired MovieService movieService;
    @Autowired RoomService roomService;
    @Autowired SessionService sessionService;
    @Autowired MovieRepository movieRepository;
    @Autowired RoomRepository roomRepository;
    @Autowired SessionRepository sessionRepository;
    @Autowired EntityManager entityManager;

    @Test
    void persistsCrudRelationshipsAndReloadsAfterPersistenceContextClear() {
        Movie movie = movieService.create("Database Film", "Director", 100, "Drama", "Tous publics", LocalDate.of(2025, 1, 1));
        Room room = roomService.create("Salle Persistante", 8, 12);
        Session session = sessionService.schedule("VF", movie, room, LocalDateTime.of(2030, 1, 1, 18, 0));
        entityManager.flush();
        Long sessionId = session.getId();
        entityManager.clear();

        Session reloaded = sessionService.findById(sessionId);
        assertEquals("Database Film", reloaded.getMovie().getTitle());
        assertEquals("Salle Persistante", reloaded.getRoom().getName());
        assertEquals(96, reloaded.getRoom().getCapacity());
        assertEquals(1, movieService.findAll().size());
        assertEquals(1, roomService.findAll().size());
    }

    @Test
    void preservesCrudAndBlocksDeletionOfReferencedRecords() {
        Movie movie = movieService.create("Before", "Director", 90, "Drama", "Tous publics", LocalDate.of(2024, 2, 2));
        Room room = roomService.create("Salle CRUD", 5, 10);
        movieService.update(new Movie(movie.getId(), "After", "Director", 95, "Drama", "Tous publics", LocalDate.of(2024, 2, 2)));
        roomService.update(new Room(room.getId(), "Salle CRUD Modifiée", 6, 10));
        assertEquals("After", movieService.findById(movie.getId()).getTitle());
        assertEquals(60, roomService.findById(room.getId()).getCapacity());

        sessionService.schedule("VO", movie, room, LocalDateTime.of(2030, 3, 1, 18, 0));
        assertThrows(IllegalArgumentException.class, () -> roomService.delete(room.getId()));
        assertThrows(IllegalArgumentException.class, () -> movieService.delete(movie.getId()));

        Movie disposable = movieService.create("Disposable", "Director", 80, "Drama", "Tous publics", LocalDate.of(2024, 2, 2));
        Room emptyRoom = roomService.create("Empty Room", 2, 4);
        movieService.delete(disposable.getId());
        roomService.delete(emptyRoom.getId());
        assertFalse(movieRepository.existsById(disposable.getId()));
        assertFalse(roomRepository.existsById(emptyRoom.getId()));
    }

    @Test
    void searchesMoviesByPartialTitleIgnoringCase() {
        movieService.create("Les Aventuriers", "Réalisateur", 95, "Aventure", "Tous publics", LocalDate.of(2024, 1, 1));
        movieService.create("Autre film", "Réalisateur", 80, "Drame", "Tous publics", LocalDate.of(2024, 1, 1));
        assertEquals("Les Aventuriers", movieService.searchByTitle("AVENT").get(0).getTitle());
    }

    @Test
    void rejectsOverlappingSessionsIncludingFifteenMinuteIntermission() {
        Movie movie = movieService.create("Schedule Film", "Director", 120, "Drama", "Tous publics", LocalDate.of(2024, 2, 2));
        Room room = roomService.create("Schedule Room", 6, 10);
        sessionService.schedule("VF", movie, room, LocalDateTime.of(2030, 4, 1, 18, 0));
        assertThrows(ScheduleConflictException.class, () -> sessionService.schedule("3D", movie, room, LocalDateTime.of(2030, 4, 1, 20, 0)));
        assertDoesNotThrow(() -> sessionService.schedule("VO", movie, room, LocalDateTime.of(2030, 4, 1, 20, 15)));
        assertEquals(2, sessionRepository.count());
    }
}
