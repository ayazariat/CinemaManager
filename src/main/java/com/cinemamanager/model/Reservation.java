package com.cinemamanager.model;

import com.cinemamanager.exception.ReservationStateException;
import com.cinemamanager.pattern.state.ReservationStates;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Réservation persistante et délégation des transitions au pattern State. */
@Entity
@Table(name = "reservations")
public class Reservation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "client_id") private Client client;
    @Enumerated(EnumType.STRING) @Column(name = "client_category", length = 16) private CategorieClient categorieClient;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "session_id", nullable = false) private Session session;
    @ManyToMany
    @JoinTable(name = "reservation_seats", joinColumns = @JoinColumn(name = "reservation_id"), inverseJoinColumns = @JoinColumn(name = "seat_id"))
    private List<Seat> seats = new ArrayList<>();
    @Enumerated(EnumType.STRING) @Column(name = "status", length = 20) private StatutReservation statut = StatutReservation.EN_ATTENTE;
    @Column(name = "created_at") private LocalDateTime creeLe;
    @Column(name = "hold_expires_at") private LocalDateTime expireLe;
    @Column(name = "total_amount", precision = 10, scale = 2) private BigDecimal montantTotal;
    @Enumerated(EnumType.STRING) @Column(name = "payment_status", length = 20) private StatutPaiement statutPaiement = StatutPaiement.NON_PAYE;
    @Column(name = "payment_reference", length = 64) private String referencePaiement;
    @Column(name = "paid_at") private LocalDateTime payeLe;
    @Column(name = "refunded_at") private LocalDateTime rembourseLe;
    @Version private Long version;
    @Transient private com.cinemamanager.pattern.state.ReservationState etatCourant;

    protected Reservation() { }

    public Reservation(Client client, Session session, List<Seat> seats, BigDecimal montantTotal,
                       LocalDateTime creeLe, LocalDateTime expireLe) {
        this.client = Objects.requireNonNull(client, "Le client est obligatoire.");
        this.categorieClient = client.categorie();
        this.session = Objects.requireNonNull(session, "La séance est obligatoire.");
        this.seats = new ArrayList<>(Objects.requireNonNull(seats, "Les sièges sont obligatoires."));
        if (this.seats.isEmpty()) throw new IllegalArgumentException("Sélectionnez au moins un siège.");
        this.montantTotal = Objects.requireNonNull(montantTotal, "Le montant est obligatoire.").setScale(2);
        this.creeLe = Objects.requireNonNull(creeLe, "La date de création est obligatoire.");
        this.expireLe = Objects.requireNonNull(expireLe, "La date d'expiration du verrou est obligatoire.");
        this.statut = StatutReservation.EN_ATTENTE;
        this.statutPaiement = StatutPaiement.NON_PAYE;
    }

    @PrePersist
    void defaultsForLegacyRows() {
        if (statut == null) statut = StatutReservation.EN_ATTENTE;
        if (statutPaiement == null) statutPaiement = StatutPaiement.NON_PAYE;
    }

    public Long getId() { return id; }
    public Client getClient() { return client; }
    public CategorieClient getCategorieClient() { return categorieClient == null && client != null ? client.categorie() : categorieClient; }
    public Session getSession() { return session; }
    public List<Seat> getSeats() { return seats; }
    public StatutReservation getStatut() { return statut == null ? StatutReservation.EN_ATTENTE : statut; }
    public LocalDateTime getCreeLe() { return creeLe; }
    public LocalDateTime getExpireLe() { return expireLe; }
    public BigDecimal getMontantTotal() { return montantTotal == null ? BigDecimal.ZERO.setScale(2) : montantTotal; }
    public StatutPaiement getStatutPaiement() { return statutPaiement == null ? StatutPaiement.NON_PAYE : statutPaiement; }
    public String getReferencePaiement() { return referencePaiement; }
    public LocalDateTime getPayeLe() { return payeLe; }
    public LocalDateTime getRembourseLe() { return rembourseLe; }
    public Long getVersion() { return version; }

    public void confirmer(LocalDateTime maintenant) { state().confirmer(this, maintenant); }
    public void verifierPaiement(LocalDateTime maintenant) { state().verifierPaiement(this, maintenant); }
    public void annuler(LocalDateTime maintenant) { state().annuler(this, maintenant); }
    public void verifierRemboursement() { state().verifierRemboursement(this); }
    public void rembourser() { state().rembourser(this); }
    public void expirer() { state().expirer(this); }

    public void changerEtat(StatutReservation nouveau) {
        statut = Objects.requireNonNull(nouveau);
        etatCourant = null;
    }
    public void setStatutPaiement(StatutPaiement statutPaiement) { this.statutPaiement = Objects.requireNonNull(statutPaiement); }
    public void setReferencePaiement(String referencePaiement) { this.referencePaiement = referencePaiement; }
    public void setPayeLe(LocalDateTime payeLe) { this.payeLe = payeLe; }
    public void setRembourseLe(LocalDateTime rembourseLe) { this.rembourseLe = rembourseLe; }
    public void prolongerVerrou(LocalDateTime nouvelleExpiration) { expireLe = nouvelleExpiration; }
    public void libererSieges() { seats.clear(); }

    private com.cinemamanager.pattern.state.ReservationState state() {
        if (etatCourant == null) etatCourant = ReservationStates.pour(getStatut());
        return etatCourant;
    }
}
