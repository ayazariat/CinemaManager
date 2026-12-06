package com.cinemamanager;

import com.cinemamanager.api.dto.CreationReservationRequest;
import com.cinemamanager.exception.ScheduleConflictException;
import com.cinemamanager.model.Movie;
import com.cinemamanager.model.Room;
import com.cinemamanager.model.Session;
import com.cinemamanager.model.StatutReservation;
import com.cinemamanager.repository.ReservationRepository;
import com.cinemamanager.service.MovieService;
import com.cinemamanager.service.ReservationService;
import com.cinemamanager.service.RoomService;
import com.cinemamanager.service.SessionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class ReservationConcurrencyTest {
    @Autowired MovieService movies;
    @Autowired RoomService rooms;
    @Autowired SessionService sessions;
    @Autowired ReservationService reservationsService;
    @Autowired ReservationRepository reservations;

    @Test @Timeout(20)
    void unSiegeNePeutEtrePrisQueParUneRequeteConcurrente() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Movie movie = movies.create("Concurrence " + suffix, "Director", 90, "Drama", "Tous publics", LocalDate.now().minusDays(1));
        Room room = rooms.create("Concurrence " + suffix, 1, 1);
        Session session = sessions.schedule("VF", movie, room, LocalDateTime.now().plusDays(4).withHour(18).withMinute(0).withSecond(0).withNano(0));
        Long seatId = room.getSeats().get(0).getId();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            var first = pool.submit(() -> tenterReservation(session.getId(), seatId, suffix + "-a@example.test", ready, start));
            var second = pool.submit(() -> tenterReservation(session.getId(), seatId, suffix + "-b@example.test", ready, start));
            ready.await();
            start.countDown();
            boolean resultA = first.get();
            boolean resultB = second.get();
            assertNotEquals(resultA, resultB, "Une seule requête concurrente doit obtenir le siège.");
        } finally { pool.shutdownNow(); }
        var active = reservations.findBySession_Id(session.getId()).stream()
                .filter(r -> r.getStatut() == StatutReservation.EN_ATTENTE).toList();
        assertEquals(1, active.size());
    }

    private boolean tenterReservation(Long sessionId, Long seatId, String email,
                                      CountDownLatch ready, CountDownLatch start) {
        ready.countDown();
        try {
            start.await();
            reservationsService.creer(new CreationReservationRequest(sessionId, "Concurrent", email, 30,
                    false, java.util.List.of(seatId), "CONCURRENCE"));
            return true;
        } catch (ScheduleConflictException conflict) {
            return false;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(interrupted);
        }
    }
}
