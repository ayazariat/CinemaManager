package com.cinemamanager.service;

import com.cinemamanager.exception.EntityNotFoundException;
import com.cinemamanager.model.Movie;
import com.cinemamanager.repository.MovieRepository;

import java.util.List;
import java.util.Locale;
import java.time.LocalDate;

/** Logique métier de gestion du catalogue de films. */
public class MovieService {
    private final MovieRepository movies;

    public MovieService(MovieRepository movies) {
        if (movies == null) throw new IllegalArgumentException("Le repository des films est obligatoire.");
        this.movies = movies;
    }

    public synchronized Movie add(Movie movie) {
        if (movie == null) throw new IllegalArgumentException("Le film est obligatoire.");
        if (movies.existsById(movie.getId())) throw new IllegalArgumentException("Un film utilise déjà cet identifiant.");
        return movies.save(movie);
    }

    /** Creates a movie and assigns the next available in-memory identifier. */
    public synchronized Movie create(String title, String director, int duration, String genre,
                                     String ageRating, LocalDate releaseDate) {
        long nextId = movies.findAll().stream().mapToLong(Movie::getId).max().orElse(0L) + 1;
        return add(new Movie(nextId, title, director, duration, genre, ageRating, releaseDate));
    }

    public List<Movie> findAll() { return movies.findAll(); }

    public Movie findById(Long id) {
        return movies.findById(id).orElseThrow(() -> new EntityNotFoundException("Film introuvable : " + id));
    }

    public List<Movie> searchByTitle(String query) {
        if (query == null || query.isBlank()) return findAll();
        String normalized = query.trim().toLowerCase(Locale.ROOT);
        return movies.findAll().stream()
                .filter(movie -> movie.getTitle().toLowerCase(Locale.ROOT).contains(normalized))
                .toList();
    }

    public Movie update(Movie movie) {
        if (movie == null) throw new IllegalArgumentException("Le film est obligatoire.");
        findById(movie.getId());
        return movies.save(movie);
    }

    public void delete(Long id) {
        findById(id);
        movies.deleteById(id);
    }
}
