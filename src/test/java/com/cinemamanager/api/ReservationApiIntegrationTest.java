package com.cinemamanager.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.cinemamanager.model.Movie;
import com.cinemamanager.model.Room;
import com.cinemamanager.model.Seat;
import com.cinemamanager.model.Session;
import com.cinemamanager.service.MovieService;
import com.cinemamanager.service.RoomService;
import com.cinemamanager.service.SessionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ReservationApiIntegrationTest {
    @Autowired private TestRestTemplate http;
    @Autowired private ObjectMapper mapper;
    @Autowired private MovieService movies;
    @Autowired private RoomService rooms;
    @Autowired private SessionService sessions;

    @Test void tarifPaiementAnnulationRemboursementHistoriqueEtSiegesSontIntegres() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Movie movie = movies.create("Sprint 2 " + suffix, "Réalisateur", 100, "Drame", "Tous publics", LocalDate.now().minusDays(20));
        Room room = rooms.create("Réservations " + suffix, 2, 2);
        Seat vip = room.getSeats().stream().filter(Seat::isVip).findFirst().orElseThrow();
        LocalDate saturday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.SATURDAY)).plusWeeks(2);
        Session session = sessions.schedule("3D", movie, room, LocalDateTime.of(saturday, LocalTime.of(18, 0)));

        ResponseEntity<String> grid = http.getForEntity("/api/tarifs", String.class);
        assertEquals(HttpStatus.OK, grid.getStatusCode());
        assertTrue(grid.getBody().contains("SURCHARGE_3D"));

        ResponseEntity<String> available = http.getForEntity("/api/sessions/{id}/sieges/disponibles", String.class, session.getId());
        assertEquals(HttpStatus.OK, available.getStatusCode(), available.getBody());
        assertTrue(available.getBody().contains("\"disponible\":true"));

        ResponseEntity<String> created = http.postForEntity("/api/reservations", Map.of(
                "sessionId", session.getId(), "nom", "Client Sprint 2", "email", "client-" + suffix + "@example.test",
                "age", 30, "justificatifEtudiantValide", false, "seatIds", new long[]{vip.getId()}, "acteur", "TEST"), String.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode(), created.getBody());
        JsonNode reservation = mapper.readTree(created.getBody());
        long reservationId = reservation.get("id").asLong();
        assertEquals("CONFIRMEE", reservation.get("statut").asText());
        assertEquals(0, reservation.get("montantTotal").decimalValue().compareTo(new java.math.BigDecimal("15.00")));
        assertNotNull(reservation.get("expireLe"));

        ResponseEntity<String> occupied = http.getForEntity("/api/sessions/{id}/sieges/disponibles", String.class, session.getId());
        assertTrue(occupied.getBody().contains("\"disponible\":false"));

        ResponseEntity<String> paid = http.postForEntity("/api/reservations/{id}/paiement", Map.of("acteur", "TEST"), String.class, reservationId);
        assertEquals(HttpStatus.OK, paid.getStatusCode(), paid.getBody());
        assertEquals("PAYE", mapper.readTree(paid.getBody()).get("statut").asText());
        assertEquals("CONFIRMEE", mapper.readTree(paid.getBody()).get("statutReservation").asText());

        ResponseEntity<String> cancelled = http.postForEntity("/api/reservations/{id}/annulation", Map.of("acteur", "TEST"), String.class, reservationId);
        assertEquals(HttpStatus.OK, cancelled.getStatusCode(), cancelled.getBody());
        assertEquals("REMBOURSEE", mapper.readTree(cancelled.getBody()).get("statut").asText());
        assertEquals("REMBOURSE", mapper.readTree(cancelled.getBody()).get("statutPaiement").asText());

        JsonNode history = mapper.readTree(http.getForEntity("/api/reservations/{id}/historique", String.class, reservationId).getBody());
        assertEquals(4, history.size());
        assertEquals("EN_ATTENTE", history.get(0).get("nouvelEtat").asText());
        assertEquals("CONFIRMEE", history.get(1).get("nouvelEtat").asText());
        assertEquals("ANNULEE", history.get(2).get("nouvelEtat").asText());
        assertEquals("REMBOURSEE", history.get(3).get("nouvelEtat").asText());

        ResponseEntity<String> released = http.getForEntity("/api/sessions/{id}/sieges/disponibles", String.class, session.getId());
        assertTrue(released.getBody().contains("\"disponible\":true"));
    }
}
