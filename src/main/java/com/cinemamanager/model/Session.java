package com.cinemamanager.model;

import jakarta.persistence.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Séance planifiée dans une salle pour un film donné. */
@Entity
@Table(name = "sessions")
public class Session {
    public static final int INTERMISSION_MINUTES = 15;
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "movie_id", nullable = false) private Movie movie;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "room_id", nullable = false) private Room room;
    @Column(name = "starts_at", nullable = false) private LocalDateTime dateTime;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private FormatSeance format;
    // Colonne héritée conservée pour lire les lignes créées avant le retrait des sous-classes.
    @Column(name = "session_type", nullable = false, length = 31) private String legacyType = "Session";
    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Reservation> reservations = new ArrayList<>();

    protected Session() { }
    public Session(Long id, Movie movie, Room room, LocalDateTime dateTime, FormatSeance format) {
        this.id = id;
        this.movie = Objects.requireNonNull(movie, "Le film est obligatoire.");
        this.room = Objects.requireNonNull(room, "La salle est obligatoire.");
        this.format = Objects.requireNonNull(format, "Le format est obligatoire.");
        this.dateTime = Objects.requireNonNull(dateTime, "La date et l'heure sont obligatoires.");
    }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Movie getMovie() { return movie; }
    public Room getRoom() { return room; }
    public LocalDateTime getDateTime() { return dateTime; }
    /** Alias métier français de la date de début. */
    public LocalDateTime getDateDebut() { return dateTime; }
    public void setDateTime(LocalDateTime dateTime) { this.dateTime = Objects.requireNonNull(dateTime, "La date et l'heure sont obligatoires."); }
    public FormatSeance getFormat() { return format; }
    public Duration getOccupancyDuration() { return Duration.ofMinutes((long) movie.getDuration() + INTERMISSION_MINUTES); }
    public LocalDateTime getEndDateTime() { return dateTime.plus(getOccupancyDuration()); }
    /** Heure de fin incluant le film et le quart d'heure de nettoyage. */
    public LocalDateTime calculerHeureFin() { return getEndDateTime(); }
    public int getCapacity() { return room.getCapacity(); }
    /** Retourne le nombre total de sièges de la salle. */
    public int getCapacite() { return getCapacity(); }
    public int getPlacesOccupees() { return reservations.stream().mapToInt(r -> r.getSeats().size()).sum(); }
    public int getPlacesLibres() { return Math.max(0, getCapacity() - getPlacesOccupees()); }
    /** Alias métier pour consulter le nombre de sièges libres. */
    public int getPlacesLibresCount() { return getPlacesLibres(); }
    /** Les sièges restent libres tant qu'aucune réservation ne les référence. */
    public boolean isSeatAvailable(Seat seat) {
        return reservations.stream().noneMatch(r -> r.getSeats().contains(seat));
    }
    /** Vérifie la disponibilité d'un siège sur cette séance. */
    public boolean estSiegeDisponible(Seat seat) { return isSeatAvailable(seat); }
    public List<Reservation> getReservations() { return reservations; }
}
