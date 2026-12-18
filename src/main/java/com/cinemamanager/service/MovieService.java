package com.cinemamanager.service;

import com.cinemamanager.exception.EntityNotFoundException;
import com.cinemamanager.model.Movie;
import com.cinemamanager.repository.MovieRepository;
import com.cinemamanager.repository.SessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;
import java.time.LocalDateTime;

@Service
@Transactional
public class MovieService {
    private final MovieRepository movies;
    private final SessionRepository sessions;
    public MovieService(MovieRepository movies, SessionRepository sessions) {
        this.movies = movies; this.sessions = sessions;
    }
    public Movie add(Movie movie) {
        if (movie == null) throw new IllegalArgumentException("Le film est obligatoire.");
        if (movie.getId() != null && movies.existsById(movie.getId())) throw new IllegalArgumentException("Un film utilise déjà cet identifiant.");
        return movies.save(movie);
    }
    public Movie create(String title, String director, int duration, String genre, String ageRating, LocalDate releaseDate,
                        String description, String posterUrl, String trailerUrl) {
        return add(withExtras(title, director, duration, genre, ageRating, releaseDate, description, posterUrl, trailerUrl));
    }

    public Movie create(String title, String director, int duration, String genre, String ageRating, LocalDate releaseDate) {
        return add(withExtras(title, director, duration, genre, ageRating, releaseDate, null, null, null));
    }

    private Movie withExtras(String title, String director, int duration, String genre, String ageRating, LocalDate releaseDate,
                             String description, String posterUrl, String trailerUrl) {
        Movie movie = new Movie(null, title, director, duration, genre, ageRating, releaseDate);
        movie.setDescription(description);
        movie.setPosterUrl(posterUrl);
        movie.setTrailerUrl(trailerUrl);
        return movie;
    }
    @Transactional(readOnly = true)
    public List<Movie> findAll() { return movies.findAll(); }
    @Transactional(readOnly = true)
    public Movie findById(Long id) { return movies.findById(id).orElseThrow(() -> new EntityNotFoundException("Film introuvable : " + id)); }
    @Transactional(readOnly = true)
    public List<Movie> searchByTitle(String query) { return query == null || query.isBlank() ? findAll() : movies.findByTitleContainingIgnoreCase(query.trim()); }
    public Movie update(Movie movie) {
        if (movie == null) throw new IllegalArgumentException("Le film est obligatoire.");
        Movie stored = findById(movie.getId());
        stored.setTitle(movie.getTitle()); stored.setDirector(movie.getDirector()); stored.setDuration(movie.getDuration());
        stored.setGenre(movie.getGenre()); stored.setAgeRating(movie.getAgeRating()); stored.setReleaseDate(movie.getReleaseDate());
        stored.setDescription(movie.getDescription()); stored.setPosterUrl(movie.getPosterUrl()); stored.setTrailerUrl(movie.getTrailerUrl());
        return movies.save(stored);
    }
    public void delete(Long id) {
        Movie movie = findById(id);
        if (sessions.existsByMovie_IdAndDateTimeAfter(id, LocalDateTime.now())) throw new IllegalArgumentException("Suppression interdite : ce film possède une séance future.");
        movies.delete(movie);
    }
}
