package com.cinemamanager.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "reservation_history", indexes = @Index(name = "idx_reservation_history_reservation_time", columnList = "reservation_id, transition_at"))
public class ReservationHistorique {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "reservation_id", nullable = false) private Reservation reservation;
    @Enumerated(EnumType.STRING) @Column(name = "old_status", length = 20) private StatutReservation ancienEtat;
    @Enumerated(EnumType.STRING) @Column(name = "new_status", nullable = false, length = 20) private StatutReservation nouvelEtat;
    @Column(name = "transition_at", nullable = false) private LocalDateTime dateTransition;
    @Column(length = 120) private String acteur;

    protected ReservationHistorique() { }
    public ReservationHistorique(Reservation reservation, StatutReservation ancienEtat, StatutReservation nouvelEtat,
                                 LocalDateTime dateTransition, String acteur) {
        this.reservation = reservation;
        this.ancienEtat = ancienEtat;
        this.nouvelEtat = nouvelEtat;
        this.dateTransition = dateTransition;
        this.acteur = acteur;
    }
    public Long getId() { return id; }
    public Reservation getReservation() { return reservation; }
    public StatutReservation getAncienEtat() { return ancienEtat; }
    public StatutReservation getNouvelEtat() { return nouvelEtat; }
    public LocalDateTime getDateTransition() { return dateTransition; }
    public String getActeur() { return acteur; }
}
