package com.cinemamanager.service;

import com.cinemamanager.api.dto.*;
import com.cinemamanager.exception.*;
import com.cinemamanager.model.*;
import com.cinemamanager.pattern.observer.*;
import com.cinemamanager.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/** Orchestration transactionnelle de la réservation, des places, du paiement et de l'historique. */
@Service
@Transactional
public class ReservationService {
    private static final List<StatutReservation> STATUTS_OCCUPANTS = List.of(StatutReservation.EN_ATTENTE, StatutReservation.CONFIRMEE);
    private final ReservationRepository reservations;
    private final ReservationHistoriqueRepository historique;
    private final SessionRepository sessions;
    private final ClientRepository clients;
    private final CatalogueService catalogue;
    private final PaiementService paiements;
    private final ReservationNotifier notifier;
    private final Clock clock;

    public ReservationService(ReservationRepository reservations, ReservationHistoriqueRepository historique,
                              SessionRepository sessions, ClientRepository clients, CatalogueService catalogue,
                              PaiementService paiements, ReservationNotifier notifier, Clock clock) {
        this.reservations = reservations;
        this.historique = historique;
        this.sessions = sessions;
        this.clients = clients;
        this.catalogue = catalogue;
        this.paiements = paiements;
        this.notifier = notifier;
        this.clock = clock;
    }

    public ReservationResponse creer(CreationReservationRequest request) {
        Objects.requireNonNull(request, "La demande de réservation est obligatoire.");
        Session session = sessionVerrouillee(request.sessionId());
        LocalDateTime now = maintenant();
        expirerPourSession(session.getId(), now);
        List<Seat> seats = verifierSieges(session, request.seatIds());
        Client client = enregistrerClient(request.nom(), request.email(), request.age(), request.justificatifEtudiantValide());
        var tarif = catalogue.calculerTarifReservation(client, session, seats);
        Reservation reservation = new Reservation(client, session, seats, tarif.total(), now, now.plusMinutes(5));
        Reservation saved = reservations.saveAndFlush(reservation);
        notifier.publier(new ReservationEvenement(saved.getId(), null, StatutReservation.EN_ATTENTE, now, acteur(request.acteur(), "CLIENT")));
        return reponse(saved);
    }

    @Transactional(noRollbackFor = {PaiementRefuseException.class, ScheduleConflictException.class})
    public ReservationResponse payer(Long id, String acteur) { return payer(id, acteur, true); }

    @Transactional(noRollbackFor = {PaiementRefuseException.class, ScheduleConflictException.class})
    public ReservationResponse payer(Long id, String acteur, boolean accepterSimulation) {
        Reservation reservation = reservationVerrouillee(id);
        LocalDateTime now = maintenant();
        if (reservation.getStatut() == StatutReservation.EN_ATTENTE && reservation.getExpireLe() != null && !now.isBefore(reservation.getExpireLe())) {
            transition(reservation, StatutReservation.EXPIREE, now, acteur(acteur, "SYSTEME"), reservation::expirer);
            throw new ScheduleConflictException("Le verrouillage des sièges a expiré; créez une nouvelle réservation.");
        }
        reservation.verifierPaiement(now);
        com.cinemamanager.model.Paiement payment;
        try {
            payment = paiements.payer(reservation, accepterSimulation);
        } catch (PaiementRefuseException failure) {
            try {
                reservation.setStatutPaiement(paiements.trouver(reservation.getId()).getStatut());
                reservations.saveAndFlush(reservation);
            } catch (EntityNotFoundException ignored) { }
            throw failure;
        }
        reservation.setStatutPaiement(StatutPaiement.PAYE);
        reservation.setPayeLe(payment.getPayeLe());
        reservation.setReferencePaiement(payment.getReference());
        transition(reservation, StatutReservation.CONFIRMEE, now, acteur(acteur, "CLIENT"), () -> reservation.confirmer(now));
        reservations.saveAndFlush(reservation);
        return reponse(reservation);
    }

    @Transactional(noRollbackFor = PaiementRefuseException.class)
    public ReservationResponse annuler(Long id, String acteur) {
        Reservation reservation = reservationVerrouillee(id);
        LocalDateTime now = maintenant();
        StatutReservation ancien = reservation.getStatut();
        transition(reservation, StatutReservation.ANNULEE, now, acteur(acteur, "CLIENT"), () -> reservation.annuler(now));
        if (ancien == StatutReservation.CONFIRMEE) {
            reservation.verifierRemboursement();
            var paiement = paiements.rembourser(reservation);
            transition(reservation, StatutReservation.REMBOURSEE, maintenant(), acteur(acteur, "SYSTEME"), reservation::rembourser);
            reservation.setStatutPaiement(StatutPaiement.REMBOURSE);
            reservation.setRembourseLe(paiement.getRembourseLe());
        }
        reservations.saveAndFlush(reservation);
        return reponse(reservation);
    }

    /** Remboursement distinct pour permettre une nouvelle tentative après un échec du simulateur. */
    public ReservationResponse rembourser(Long id, String acteur) {
        Reservation reservation = reservationVerrouillee(id);
        reservation.verifierRemboursement();
        var payment = paiements.rembourser(reservation);
        transition(reservation, StatutReservation.REMBOURSEE, maintenant(), acteur(acteur, "SYSTEME"), reservation::rembourser);
        reservation.setStatutPaiement(StatutPaiement.REMBOURSE);
        reservation.setRembourseLe(payment.getRembourseLe());
        reservations.saveAndFlush(reservation);
        return reponse(reservation);
    }

    public ReservationResponse trouver(Long id) {
        Reservation reservation = reservations.findDetailsById(id)
                .orElseThrow(() -> new EntityNotFoundException("Réservation introuvable : " + id));
        return reponse(reservation);
    }

    @Transactional(readOnly = true)
    public void verifierAccesReservation(Long id, String email, boolean administrateur) {
        if (administrateur) return;
        Reservation reservation = reservations.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Réservation introuvable : " + id));
        if (reservation.getClient() == null || email == null || !reservation.getClient().getEmail().equalsIgnoreCase(email))
            throw new EntityNotFoundException("Réservation introuvable : " + id);
    }

    public Paiement paiement(Long reservationId) {
        trouverEntite(reservationId);
        return paiements.trouver(reservationId);
    }

    public List<ReservationResponse> parSession(Long sessionId) {
        Session session = sessionVerrouillee(sessionId);
        expirerPourSession(sessionId, maintenant());
        return reservations.findBySession_Id(session.getId()).stream().map(this::reponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> toutesReservations(String recherche, String statut, LocalDateTime debut, LocalDateTime fin,
                                                        Long filmId, Long sessionId) {
        String term = recherche == null ? "" : recherche.trim().toLowerCase(Locale.ROOT);
        StatutReservation state = statut == null || statut.isBlank() ? null : StatutReservation.valueOf(statut.toUpperCase(Locale.ROOT));
        return reservations.findAllByOrderByCreeLeDesc().stream()
                .filter(r -> state == null || r.getStatut() == state)
                .filter(r -> debut == null || (r.getCreeLe() != null && !r.getCreeLe().isBefore(debut)))
                .filter(r -> fin == null || (r.getCreeLe() != null && !r.getCreeLe().isAfter(fin)))
                .filter(r -> filmId == null || filmId.equals(r.getSession().getMovie().getId()))
                .filter(r -> sessionId == null || sessionId.equals(r.getSession().getId()))
                .filter(r -> term.isEmpty() || (r.getClient() != null && r.getClient().nom().toLowerCase(Locale.ROOT).contains(term))
                        || (r.getClient() != null && r.getClient().email().toLowerCase(Locale.ROOT).contains(term))
                        || r.getSession().getMovie().getTitle().toLowerCase(Locale.ROOT).contains(term)
                        || String.valueOf(r.getId()).contains(term))
                .map(this::reponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> recentes(int limite) {
        return reservations.findAllByOrderByCreeLeDesc().stream().limit(Math.max(1, limite)).map(this::reponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> parClient(String email) {
        if (email == null || email.isBlank()) return List.of();
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        return reservations.findAllByOrderByCreeLeDesc().stream()
                .filter(r -> r.getClient() != null && r.getClient().email().equalsIgnoreCase(normalized))
                .map(this::reponse).toList();
    }

    @Transactional(readOnly = true)
    public List<RemplissageResponse> remplissages() {
        return sessions.findAll().stream().map(session -> {
            int capacite = session.getRoom().getCapacity();
            int occupees = (int) reservations.findBySession_Id(session.getId()).stream()
                    .filter(r -> STATUTS_OCCUPANTS.contains(r.getStatut()))
                    .mapToLong(r -> r.getSeats().size()).sum();
            int disponibles = Math.max(0, capacite - occupees);
            int taux = capacite == 0 ? 0 : (int) Math.round(occupees * 100.0 / capacite);
            return new RemplissageResponse(session.getId(), capacite, occupees, disponibles, taux, disponibles == 0 && capacite > 0);
        }).toList();
    }

    public List<SiegeDisponibleResponse> siegesDisponibles(Long sessionId) {
        Session session = sessionVerrouillee(sessionId);
        expirerPourSession(sessionId, maintenant());
        Set<Long> occupes = reservationsOccupantes(sessionId).stream()
                .flatMap(r -> r.getSeats().stream()).map(Seat::getId).collect(Collectors.toSet());
        return session.getRoom().getSeats().stream()
                .sorted(Comparator.comparing(Seat::getRow).thenComparingInt(Seat::getNumber))
                .map(s -> new SiegeDisponibleResponse(s.getId(), s.getRow(), s.getNumber(), s.isVip(), !occupes.contains(s.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationHistoriqueResponse> historique(Long reservationId) {
        trouverEntite(reservationId);
        return historique.findByReservation_IdOrderByDateTransitionAscIdAsc(reservationId).stream()
                .map(h -> new ReservationHistoriqueResponse(h.getId(), reservationId, h.getAncienEtat(),
                        h.getNouvelEtat(), h.getDateTransition(), h.getActeur())).toList();
    }

    public TarifReservationResponse devis(CalculTarifRequest request) {
        Session session = sessions.findById(request.sessionId())
                .orElseThrow(() -> new EntityNotFoundException("Séance introuvable : " + request.sessionId()));
        List<Seat> seats = verifierSieges(session, request.seatIds());
        Client client = new Client("Devis", "devis@example.test", request.age(), request.justificatifEtudiantValide());
        return catalogue.calculerTarifReservation(client, session, seats);
    }

    public void expirer(Long id) {
        Reservation reservation = reservations.findForUpdateById(id).orElse(null);
        if (reservation == null || reservation.getStatut() != StatutReservation.EN_ATTENTE
                || reservation.getExpireLe() == null || maintenant().isBefore(reservation.getExpireLe())) return;
        transition(reservation, StatutReservation.EXPIREE, maintenant(), "SYSTEME", reservation::expirer);
        reservations.saveAndFlush(reservation);
    }

    private void expirerPourSession(Long sessionId, LocalDateTime now) {
        for (Reservation reservation : reservationsOccupantes(sessionId)) {
            if (reservation.getStatut() == StatutReservation.EN_ATTENTE && reservation.getExpireLe() != null
                    && !now.isBefore(reservation.getExpireLe())) {
                transition(reservation, StatutReservation.EXPIREE, now, "SYSTEME", reservation::expirer);
                reservations.saveAndFlush(reservation);
            }
        }
    }

    private Session sessionVerrouillee(Long id) {
        return sessions.findForReservationById(id).orElseThrow(() -> new EntityNotFoundException("Séance introuvable : " + id));
    }

    private Reservation reservationVerrouillee(Long id) {
        return reservations.findForUpdateById(id).orElseThrow(() -> new EntityNotFoundException("Réservation introuvable : " + id));
    }

    private Reservation trouverEntite(Long id) {
        return reservations.findById(id).orElseThrow(() -> new EntityNotFoundException("Réservation introuvable : " + id));
    }

    private List<Seat> verifierSieges(Session session, List<Long> seatIds) {
        if (seatIds == null || seatIds.isEmpty()) throw new IllegalArgumentException("Sélectionnez au moins un siège.");
        Set<Long> uniques = new LinkedHashSet<>(seatIds);
        if (uniques.size() != seatIds.size()) throw new IllegalArgumentException("Un siège ne peut être sélectionné qu'une seule fois.");
        Map<Long, Seat> dansSalle = session.getRoom().getSeats().stream().collect(Collectors.toMap(Seat::getId, s -> s));
        List<Seat> seats = uniques.stream().map(dansSalle::get).toList();
        if (seats.stream().anyMatch(Objects::isNull)) throw new IllegalArgumentException("Un ou plusieurs sièges n'appartiennent pas à la salle de cette séance.");
        Set<Long> occupes = reservationsOccupantes(session.getId()).stream()
                .flatMap(r -> r.getSeats().stream()).map(Seat::getId).collect(Collectors.toSet());
        if (seats.stream().anyMatch(s -> occupes.contains(s.getId()))) throw new ScheduleConflictException("Un ou plusieurs sièges viennent d'être réservés.");
        return seats;
    }

    private Client enregistrerClient(String nom, String email, int age, boolean justificatif) {
        Client client = clients.findByEmailIgnoreCase(email.trim()).orElseGet(() -> new Client(nom, email, age, justificatif));
        if (client.getId() != null) client.mettreAJourProfil(nom, email, age, justificatif);
        return clients.save(client);
    }

    private List<Reservation> reservationsOccupantes(Long sessionId) {
        return reservations.findBySession_Id(sessionId).stream()
                .filter(r -> STATUTS_OCCUPANTS.contains(r.getStatut())).toList();
    }

    private void transition(Reservation reservation, StatutReservation prochain, LocalDateTime at,
                            String actor, Runnable operation) {
        StatutReservation ancien = reservation.getStatut();
        operation.run();
        if (reservation.getStatut() != prochain) throw new IllegalStateException("État calculé inattendu.");
        notifier.publier(new ReservationEvenement(reservation.getId(), ancien, prochain, at, actor));
    }

    private ReservationResponse reponse(Reservation reservation) {
        List<SiegeTarifeResponse> seats = reservation.getSeats().stream()
                .map(s -> catalogue.calculerTarifSiegeDetail(reservation.getCategorieClient(), reservation.getSession(), s,
                        reservation.getSession().getDateTime())).toList();
        Client client = reservation.getClient();
        String format = reservation.getSession().getFormat() == FormatSeance.FORMAT_3D ? "3D" : reservation.getSession().getFormat().name();
        return new ReservationResponse(reservation.getId(), reservation.getSession().getId(),
                reservation.getSession().getMovie().getTitle(), reservation.getSession().getDateTime(),
                client == null ? "Client historique" : client.nom(), client == null ? "" : client.email(),
                client == null ? 0 : client.age(), reservation.getCategorieClient(), reservation.getStatut(),
                reservation.getStatutPaiement(), reservation.getMontantTotal(), "DT",
                reservation.getCreeLe(), reservation.getExpireLe(), seats,
                reservation.getSession().getRoom().getName(), format);
    }

    private LocalDateTime maintenant() { return LocalDateTime.now(clock); }
    private static String acteur(String actor, String fallback) { return actor == null || actor.isBlank() ? fallback : actor.trim(); }
}
