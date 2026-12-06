package com.cinemamanager.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.cinemamanager.model.Movie;
import com.cinemamanager.model.Room;
import com.cinemamanager.model.Session;
import com.cinemamanager.service.MovieService;
import com.cinemamanager.service.RoomService;
import com.cinemamanager.service.SessionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;
import java.util.Map;
import java.time.LocalDate;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "cinema.security.enabled=true",
        "cinema.security.jwt-secret=auth-test-signing-key-not-for-production-0123456789",
        "cinema.admin.email=admin-auth-test@example.test",
        "cinema.admin.password=SecureAdminPassword123!"
})
@ActiveProfiles("test")
class AuthenticationApiTest {
    @Autowired TestRestTemplate http;
    @Autowired ObjectMapper mapper;
    @Autowired MovieService movies;
    @Autowired RoomService rooms;
    @Autowired SessionService sessions;

    @Test void autentifieClientEtAdminEtAppliqueLesRoles() throws Exception {
        assertEquals(HttpStatus.UNAUTHORIZED, http.getForEntity("/api/movies", String.class).getStatusCode());

        ResponseEntity<String> registered = http.postForEntity("/api/auth/register", Map.of(
                "name", "Client Auth", "email", "client-auth@example.test", "password", "ClientPassword123!"), String.class);
        assertEquals(HttpStatus.CREATED, registered.getStatusCode(), registered.getBody());
        JsonNode client = mapper.readTree(registered.getBody());
        assertEquals("CLIENT", client.get("user").get("role").asText());
        String clientToken = client.get("token").asText();
        assertEquals(HttpStatus.OK, authorized(HttpMethod.GET, "/api/movies", clientToken, null).getStatusCode());

        Map<String, Object> newMovie = Map.of("title", "Protected Movie", "director", "Director", "duration", 90,
                "genre", "Drama", "ageRating", "Tous publics", "releaseDate", "2026-01-01");
        assertEquals(HttpStatus.FORBIDDEN, authorized(HttpMethod.POST, "/api/movies", clientToken, newMovie).getStatusCode());

        Movie movie = movies.create("Auth Reservation", "Director", 90, "Drama", "Tous publics", LocalDate.now().minusDays(10));
        Room room = rooms.create("Auth Reservation Room", 1, 1);
        Session session = sessions.schedule("VF", movie, room, LocalDateTime.now().plusDays(5).withHour(18).withMinute(0).withSecond(0).withNano(0));
        ResponseEntity<String> booking = authorized(HttpMethod.POST, "/api/reservations", clientToken, Map.of(
                "sessionId", session.getId(), "nom", "Spoofed Name", "email", "spoofed@example.test", "age", 30,
                "justificatifEtudiantValide", false, "seatIds", new long[]{room.getSeats().get(0).getId()}));
        assertEquals(HttpStatus.CREATED, booking.getStatusCode(), booking.getBody());
        JsonNode reservation = mapper.readTree(booking.getBody());
        assertEquals("client-auth@example.test", reservation.get("email").asText());
        assertEquals("Client Auth", reservation.get("client").asText());
        String reservationPath = "/api/reservations/" + reservation.get("id").asLong();
        assertEquals(HttpStatus.OK, authorized(HttpMethod.GET, reservationPath, clientToken, null).getStatusCode());

        ResponseEntity<String> anotherClient = http.postForEntity("/api/auth/register", Map.of(
                "name", "Other Client", "email", "other-client@example.test", "password", "OtherClientPassword123!"), String.class);
        String otherToken = mapper.readTree(anotherClient.getBody()).get("token").asText();
        assertEquals(HttpStatus.NOT_FOUND, authorized(HttpMethod.GET, reservationPath, otherToken, null).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, authorized(HttpMethod.GET, "/api/sessions/" + session.getId() + "/reservations", clientToken, null).getStatusCode());

        ResponseEntity<String> loggedIn = http.postForEntity("/api/auth/login", Map.of(
                "email", "admin-auth-test@example.test", "password", "SecureAdminPassword123!"), String.class);
        assertEquals(HttpStatus.OK, loggedIn.getStatusCode(), loggedIn.getBody());
        JsonNode admin = mapper.readTree(loggedIn.getBody());
        assertEquals("ADMIN", admin.get("user").get("role").asText());
        assertEquals(HttpStatus.CREATED, authorized(HttpMethod.POST, "/api/movies", admin.get("token").asText(), newMovie).getStatusCode());
        assertEquals(HttpStatus.OK, authorized(HttpMethod.GET, reservationPath, admin.get("token").asText(), null).getStatusCode());

        assertEquals(HttpStatus.UNAUTHORIZED, http.postForEntity("/api/auth/login", Map.of(
                "email", "client-auth@example.test", "password", "incorrect-password"), String.class).getStatusCode());
    }

    private ResponseEntity<String> authorized(HttpMethod method, String path, String token, Object body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return http.exchange(path, method, new HttpEntity<>(body, headers), String.class);
    }
}
