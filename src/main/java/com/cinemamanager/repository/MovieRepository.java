package com.cinemamanager.repository;

import com.cinemamanager.model.Movie;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Stockage en mémoire des films, indexé par identifiant. */
public class MovieRepository {
    private final Map<Long, Movie> movies = new LinkedHashMap<>();

    public Movie save(Movie movie) {
        if (movie == null) throw new IllegalArgumentException("Le film est obligatoire.");
        movies.put(movie.getId(), movie);
        return movie;
    }

    public Optional<Movie> findById(Long id) {
        return Optional.ofNullable(movies.get(id));
    }

    public List<Movie> findAll() {
        return List.copyOf(new ArrayList<>(movies.values()));
    }

    public boolean deleteById(Long id) {
        return movies.remove(id) != null;
    }

    public boolean existsById(Long id) {
        return movies.containsKey(id);
    }
}
