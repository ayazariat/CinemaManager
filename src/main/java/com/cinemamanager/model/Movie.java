package com.cinemamanager.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "movies")
public class Movie {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 120) private String title;
    @Column(nullable = false, length = 100) private String director;
    @Column(nullable = false) private int duration;
    @Column(nullable = false, length = 60) private String genre;
    @Column(nullable = false, length = 40) private String ageRating;
    @Column(nullable = false) private LocalDate releaseDate;
    @Column(length = 2000) private String description;
    @Column(name = "poster_url", length = 500) private String posterUrl;
    @Column(name = "trailer_url", length = 500) private String trailerUrl;
    @OneToMany(mappedBy = "movie") private List<Session> sessions = new ArrayList<>();

    protected Movie() { }
    public Movie(Long id, String title, String director, int duration, String genre, String ageRating, LocalDate releaseDate) {
        this.id = id; setTitle(title); setDirector(director); setDuration(duration);
        setGenre(genre); setAgeRating(ageRating); setReleaseDate(releaseDate);
    }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = requireText(title, "Le titre est obligatoire."); }
    public String getDirector() { return director; }
    public void setDirector(String director) { this.director = requireText(director, "Le réalisateur est obligatoire."); }
    public int getDuration() { return duration; }
    public void setDuration(int duration) { if (duration <= 0) throw new IllegalArgumentException("La durée doit être positive."); this.duration = duration; }
    public String getGenre() { return genre; }
    public void setGenre(String genre) { this.genre = requireText(genre, "Le genre est obligatoire."); }
    public String getAgeRating() { return ageRating; }
    public void setAgeRating(String ageRating) { this.ageRating = requireText(ageRating, "La classification d'âge est obligatoire."); }
    public LocalDate getReleaseDate() { return releaseDate; }
    public void setReleaseDate(LocalDate releaseDate) { if (releaseDate == null) throw new IllegalArgumentException("La date de sortie est obligatoire."); this.releaseDate = releaseDate; }
    public String getDescription() { return description == null ? "" : description; }
    public void setDescription(String description) {
        if (description == null || description.isBlank()) { this.description = null; return; }
        String value = description.trim();
        if (value.length() > 2000) throw new IllegalArgumentException("La description ne peut pas dépasser 2000 caractères.");
        this.description = value;
    }
    public String getPosterUrl() { return posterUrl; }
    public void setPosterUrl(String posterUrl) { this.posterUrl = mediaUrl(posterUrl, "L'adresse de l'affiche"); }
    public String getTrailerUrl() { return trailerUrl; }
    public void setTrailerUrl(String trailerUrl) { this.trailerUrl = mediaUrl(trailerUrl, "L'adresse de la bande-annonce"); }
    public List<Session> getSessions() { return sessions; }
    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(message);
        return value.trim();
    }
    private static String mediaUrl(String value, String label) {
        if (value == null || value.isBlank()) return null;
        String url = value.trim();
        if (url.length() > 500 || !url.matches("(?i)https://.+"))
            throw new IllegalArgumentException(label + " doit être une adresse https de 500 caractères maximum.");
        return url;
    }
}
