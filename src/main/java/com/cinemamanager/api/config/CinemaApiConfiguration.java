package com.cinemamanager.api.config;

import com.cinemamanager.repository.MovieRepository;
import com.cinemamanager.repository.RoomRepository;
import com.cinemamanager.repository.SessionRepository;
import com.cinemamanager.service.MovieService;
import com.cinemamanager.service.RoomService;
import com.cinemamanager.service.SessionService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CinemaApiConfiguration {
    @Bean public MovieRepository movieRepository() { return new MovieRepository(); }
    @Bean public RoomRepository roomRepository() { return new RoomRepository(); }
    @Bean public SessionRepository sessionRepository() { return new SessionRepository(); }
    @Bean public MovieService movieService(MovieRepository repository) { return new MovieService(repository); }
    @Bean public RoomService roomService(RoomRepository repository) { return new RoomService(repository); }
    @Bean public SessionService sessionService(MovieRepository movies, RoomRepository rooms,
                                               SessionRepository sessions) {
        return new SessionService(movies, rooms, sessions);
    }

    @Bean
    public WebMvcConfigurer cinemaCorsConfiguration() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**")
                        .allowedOrigins("http://localhost:4200")
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                        .allowedHeaders("Content-Type", "Accept")
                        .maxAge(3600);
            }
        };
    }
}
