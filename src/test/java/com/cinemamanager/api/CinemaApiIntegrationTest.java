package com.cinemamanager.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class CinemaApiIntegrationTest {
    @Autowired private TestRestTemplate http;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void supportsSprintOneCrudAndRejectsSessionConflicts() throws Exception {
        String api = "/api";

        HttpHeaders corsHeaders = new HttpHeaders();
        corsHeaders.setOrigin("http://localhost:4200");
        corsHeaders.setAccessControlRequestMethod(HttpMethod.POST);
        corsHeaders.setAccessControlRequestHeaders(java.util.List.of("content-type"));
        ResponseEntity<String> preflight = http.exchange(api + "/movies", HttpMethod.OPTIONS,
                new HttpEntity<>(corsHeaders), String.class);
        assertEquals("http://localhost:4200", preflight.getHeaders().getAccessControlAllowOrigin());

        ResponseEntity<String> createdMovie = http.postForEntity(api + "/movies", Map.of(
                "title", "API Test Feature Film", "director", "Test Director", "duration", 120,
                "genre", "Drama", "ageRating", "Tous publics", "releaseDate", "2026-11-22"), String.class);
        assertEquals(HttpStatus.CREATED, createdMovie.getStatusCode());
        JsonNode movie = objectMapper.readTree(createdMovie.getBody());
        long movieId = movie.get("id").asLong();
        assertEquals("API Test Feature Film", movie.get("title").asText());
        assertEquals(HttpStatus.OK, http.getForEntity(api + "/movies/" + movieId, String.class).getStatusCode());

        ResponseEntity<String> updatedMovie = http.exchange(api + "/movies/" + movieId, HttpMethod.PUT,
                new HttpEntity<>(Map.of("title", "Updated API Film", "director", "Test Director", "duration", 120,
                        "genre", "Drama", "ageRating", "Tous publics", "releaseDate", "2026-11-22")), String.class);
        assertEquals(HttpStatus.OK, updatedMovie.getStatusCode());
        assertEquals("Updated API Film", objectMapper.readTree(updatedMovie.getBody()).get("title").asText());

        ResponseEntity<String> createdRoom = http.postForEntity(api + "/rooms", Map.of(
                "name", "Salle VIP", "numberOfRows", 8, "seatsPerRow", 12), String.class);
        assertEquals(HttpStatus.CREATED, createdRoom.getStatusCode());
        JsonNode room = objectMapper.readTree(createdRoom.getBody());
        long roomId = room.get("id").asLong();
        assertEquals("Salle VIP", room.get("name").asText());
        assertEquals(96, room.get("capacity").asInt());

        ResponseEntity<String> updatedRoom = http.exchange(api + "/rooms/" + roomId, HttpMethod.PUT,
                new HttpEntity<>(Map.of("name", "Salle IMAX", "numberOfRows", 9, "seatsPerRow", 13)), String.class);
        assertEquals(HttpStatus.OK, updatedRoom.getStatusCode());
        assertEquals(117, objectMapper.readTree(updatedRoom.getBody()).get("capacity").asInt());
        assertEquals(HttpStatus.OK, http.getForEntity(api + "/rooms/" + roomId, String.class).getStatusCode());
        assertTrue(http.getForEntity(api + "/rooms", String.class).getBody().contains("Salle IMAX"));

        ResponseEntity<String> duplicateRoom = http.postForEntity(api + "/rooms", Map.of(
                "name", "salle imax", "numberOfRows", 4, "seatsPerRow", 10), String.class);
        assertEquals(HttpStatus.BAD_REQUEST, duplicateRoom.getStatusCode());

        Map<String, Object> sessionRequest = Map.of("movieId", movieId, "roomId", roomId,
                "dateTime", "2030-05-01T18:00:00", "format", "VF");
        ResponseEntity<String> beforeRelease = http.postForEntity(api + "/sessions", Map.of("movieId", movieId,
                "roomId", roomId, "dateTime", "2026-11-21T18:00:00", "format", "VF"), String.class);
        assertEquals(HttpStatus.CONFLICT, beforeRelease.getStatusCode());
        ResponseEntity<String> createdSession = http.postForEntity(api + "/sessions", sessionRequest, String.class);
        assertEquals(HttpStatus.CREATED, createdSession.getStatusCode());
        JsonNode session = objectMapper.readTree(createdSession.getBody());
        assertEquals("VF", session.get("format").asText());
        assertEquals("Updated API Film", session.get("movie").get("title").asText());
        assertEquals("2030-05-01T20:15:00", session.get("endDateTime").asText());
        assertEquals(HttpStatus.OK, http.getForEntity(api + "/sessions/by-movie/" + movieId, String.class).getStatusCode());

        ResponseEntity<String> conflict = http.postForEntity(api + "/sessions", Map.of("movieId", movieId,
                "roomId", roomId, "dateTime", "2030-05-01T20:00:00", "format", "3D"), String.class);
        assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
        assertNotNull(objectMapper.readTree(conflict.getBody()).get("message"));

        assertEquals(HttpStatus.BAD_REQUEST, http.exchange(api + "/movies/" + movieId, HttpMethod.DELETE,
                null, String.class).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, http.exchange(api + "/rooms/" + roomId, HttpMethod.DELETE,
                null, String.class).getStatusCode());
        ResponseEntity<String> temporaryRoom = http.postForEntity(api + "/rooms", Map.of(
                "name", "Salle temporaire", "numberOfRows", 2, "seatsPerRow", 5), String.class);
        long temporaryRoomId = objectMapper.readTree(temporaryRoom.getBody()).get("id").asLong();
        assertEquals(HttpStatus.NO_CONTENT, http.exchange(api + "/rooms/" + temporaryRoomId,
                HttpMethod.DELETE, null, String.class).getStatusCode());
        ResponseEntity<String> disposableMovie = http.postForEntity(api + "/movies", Map.of(
                "title", "Disposable API Film", "director", "Director", "duration", 80,
                "genre", "Drama", "ageRating", "Tous publics", "releaseDate", "2026-11-22"), String.class);
        long disposableMovieId = objectMapper.readTree(disposableMovie.getBody()).get("id").asLong();
        assertEquals(HttpStatus.NO_CONTENT, http.exchange(api + "/movies/" + disposableMovieId,
                HttpMethod.DELETE, null, String.class).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, http.getForEntity(api + "/movies/" + disposableMovieId, String.class).getStatusCode());
        assertTrue(http.getForEntity(api + "/sessions?date=2030-05-01", String.class).getBody().contains("Updated API Film"));
    }
}
