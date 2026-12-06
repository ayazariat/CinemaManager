package com.cinemamanager.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Résultat de la simulation de paiement/remboursement, lié à une réservation. */
@Entity
@Table(name = "payments")
public class Paiement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "reservation_id", nullable = false, unique = true) private Reservation reservation;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal montant;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private StatutPaiement statut;
    @Column(name = "paid_at") private LocalDateTime payeLe;
    @Column(name = "refunded_at") private LocalDateTime rembourseLe;
    @Column(name = "reference", length = 64) private String reference;

    protected Paiement() { }
    public Paiement(Reservation reservation, BigDecimal montant) {
        this.reservation = reservation;
        this.montant = montant.setScale(2);
        this.statut = StatutPaiement.NON_PAYE;
    }
    public Long getId() { return id; }
    public Reservation getReservation() { return reservation; }
    public BigDecimal getMontant() { return montant; }
    public StatutPaiement getStatut() { return statut; }
    public LocalDateTime getPayeLe() { return payeLe; }
    public LocalDateTime getRembourseLe() { return rembourseLe; }
    public String getReference() { return reference; }
    public void refuser() { statut = StatutPaiement.REFUSE; }
    public void accepter(LocalDateTime date, String reference) { statut = StatutPaiement.PAYE; payeLe = date; this.reference = reference; }
    public void rembourser(LocalDateTime date) { statut = StatutPaiement.REMBOURSE; rembourseLe = date; }
}
