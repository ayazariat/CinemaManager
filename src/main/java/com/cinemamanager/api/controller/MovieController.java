package com.cinemamanager.api.controller;

import com.cinemamanager.api.dto.MovieRequest;
import com.cinemamanager.api.dto.MovieResponse;
import com.cinemamanager.model.Movie;
import com.cinemamanager.service.MovieService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping("/api/movies")
public class MovieController {
    private final MovieService movies;

    public MovieController(MovieService movies) { this.movies = movies; }

    @GetMapping
    public List<MovieResponse> getMovies() { return movies.findAll().stream().map(this::response).toList(); }

    @GetMapping("/{id}")
    public MovieResponse getMovie(@PathVariable("id") Long id) { return response(movies.findById(id)); }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public MovieResponse createMovie(@Valid @RequestBody MovieRequest request) {
        return response(movies.create(request.title(), request.director(), request.duration(),
                request.genre(), request.ageRating(), request.releaseDate(),
                request.description(), request.posterUrl(), request.trailerUrl()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public MovieResponse updateMovie(@PathVariable("id") Long id, @Valid @RequestBody MovieRequest request) {
        movies.findById(id);
        Movie updated = new Movie(id, request.title(), request.director(), request.duration(),
                request.genre(), request.ageRating(), request.releaseDate());
        updated.setDescription(request.description());
        updated.setPosterUrl(request.posterUrl());
        updated.setTrailerUrl(request.trailerUrl());
        return response(movies.update(updated));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMovie(@PathVariable("id") Long id) { movies.delete(id); }

    private MovieResponse response(Movie movie) {
        return new MovieResponse(movie.getId(), movie.getTitle(), movie.getDirector(), movie.getDuration(),
                movie.getGenre(), movie.getAgeRating(), movie.getReleaseDate(),
                movie.getDescription(), movie.getPosterUrl(), movie.getTrailerUrl());
    }
}
