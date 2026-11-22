package com.cinemamanager.model;

import java.time.LocalDate;
import java.util.Objects;

/** Représente un film catalogué dans le cinéma. */
public class Movie {
    private Long id;
    private String title;
    private String director;
    private int duration;
    private String genre;
    private String ageRating;
    private LocalDate releaseDate;

    public Movie(Long id, String title, String director, int duration, String genre,
                 String ageRating, LocalDate releaseDate) {
        setId(id);
        setTitle(title);
        setDirector(director);
        setDuration(duration);
        setGenre(genre);
        setAgeRating(ageRating);
        setReleaseDate(releaseDate);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = Objects.requireNonNull(id, "L'identifiant du film est obligatoire."); }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = requireText(title, "Le titre est obligatoire."); }
    public String getDirector() { return director; }
    public void setDirector(String director) { this.director = requireText(director, "Le réalisateur est obligatoire."); }
    public int getDuration() { return duration; }
    public void setDuration(int duration) {
        if (duration <= 0) throw new IllegalArgumentException("La durée doit être positive.");
        this.duration = duration;
    }
    public String getGenre() { return genre; }
    public void setGenre(String genre) { this.genre = requireText(genre, "Le genre est obligatoire."); }
    public String getAgeRating() { return ageRating; }
    public void setAgeRating(String ageRating) { this.ageRating = requireText(ageRating, "La classification d'âge est obligatoire."); }
    public LocalDate getReleaseDate() { return releaseDate; }
    public void setReleaseDate(LocalDate releaseDate) { this.releaseDate = Objects.requireNonNull(releaseDate, "La date de sortie est obligatoire."); }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(message);
        return value.trim();
    }
}
