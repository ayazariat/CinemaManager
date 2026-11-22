package com.cinemamanager.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CinemaApiIntegrationTest {
    @Autowired private TestRestTemplate http;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void supportsSprintOneCrudAndRejectsSessionConflicts() throws Exception {
        String api = "/api";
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
                "name", "API Test Room", "numberOfRows", 10, "seatsPerRow", 12), String.class);
        assertEquals(HttpStatus.CREATED, createdRoom.getStatusCode());
        JsonNode room = objectMapper.readTree(createdRoom.getBody());
        long roomId = room.get("id").asLong();
        assertEquals(120, room.get("capacity").asInt());

        Map<String, Object> sessionRequest = Map.of("movieId", movieId, "roomId", roomId,
                "dateTime", "2030-05-01T18:00:00", "format", "VF");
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

        http.delete(api + "/movies/" + movieId);
        http.delete(api + "/rooms/" + roomId);
        assertEquals(HttpStatus.NOT_FOUND, http.getForEntity(api + "/movies/" + movieId, String.class).getStatusCode());
        assertTrue(http.getForEntity(api + "/sessions?date=2030-05-01", String.class).getBody().contains("Updated API Film"));
    }
}
