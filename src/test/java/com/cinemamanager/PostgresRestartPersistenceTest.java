package com.cinemamanager;

import com.cinemamanager.model.Movie;
import com.cinemamanager.model.Room;
import com.cinemamanager.model.Session;
import com.cinemamanager.repository.MovieRepository;
import com.cinemamanager.repository.RoomRepository;
import com.cinemamanager.repository.SessionRepository;
import com.cinemamanager.service.SessionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.test.context.SpringBootTest;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import java.time.LocalDate;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@TestPropertySource(properties = {"cinema.security.enabled=false", "cinema.security.jwt-secret=test-only-signing-key-change-before-any-real-use-123456789"})
@Testcontainers(disabledWithoutDocker = true)
class PostgresRestartPersistenceTest {
    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine")
            .withDatabaseName("cinemamanager").withUsername("cinema_test").withPassword("test-only-password");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", postgres::getJdbcUrl);
        properties.add("spring.datasource.username", postgres::getUsername);
        properties.add("spring.datasource.password", postgres::getPassword);
        properties.add("spring.jpa.hibernate.ddl-auto", () -> "update");
    }

    @Autowired MovieRepository movies;
    @Autowired RoomRepository rooms;
    @Autowired SessionService sessions;

    @Test
    void dataSurvivesStartingANewSpringApplicationContext() {
        Movie saved = movies.save(new Movie(null, "Persistent Across Restart", "Director", 100,
                "Drama", "Tous publics", LocalDate.of(2025, 1, 1)));
        Long savedId = saved.getId();
        movies.flush();
        Room savedRoom = rooms.save(new Room(null, "Persistent Room", 8, 12));
        Session savedSession = sessions.schedule("VF", saved, savedRoom, LocalDateTime.of(2030, 1, 1, 18, 0));
        Long sessionId = savedSession.getId();

        try (ConfigurableApplicationContext restarted = new SpringApplicationBuilder(ApiApplication.class)
                .web(WebApplicationType.NONE)
                .run("--spring.datasource.url=" + postgres.getJdbcUrl(),
                        "--spring.datasource.username=" + postgres.getUsername(),
                        "--spring.datasource.password=" + postgres.getPassword(),
                        "--spring.jpa.hibernate.ddl-auto=validate",
                        "--cinema.security.enabled=false",
                        "--cinema.security.jwt-secret=test-only-signing-key-change-before-any-real-use-123456789",
                        "--spring.jpa.open-in-view=false",
                        "--logging.level.root=ERROR")) {
            Movie reloaded = restarted.getBean(MovieRepository.class).findById(savedId).orElseThrow();
            assertEquals("Persistent Across Restart", reloaded.getTitle());
            Session reloadedSession = restarted.getBean(SessionRepository.class).findById(sessionId).orElseThrow();
            assertEquals("Persistent Room", reloadedSession.getRoom().getName());
            assertEquals("Persistent Across Restart", reloadedSession.getMovie().getTitle());
            assertEquals(com.cinemamanager.model.FormatSeance.VF, reloadedSession.getFormat());
        }
    }
}
