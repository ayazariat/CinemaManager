package com.cinemamanager.api.controller;

import com.cinemamanager.api.dto.*;
import com.cinemamanager.model.Paiement;
import com.cinemamanager.service.PaiementService;
import com.cinemamanager.service.ReservationFacade;
import com.cinemamanager.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

@RestController
@RequestMapping("/api")
public class ReservationController {
    private final ReservationService reservations;
    private final PaiementService paiements;
    private final ReservationFacade facade;
    public ReservationController(ReservationService reservations, PaiementService paiements, ReservationFacade facade) {
        this.reservations = reservations;
        this.paiements = paiements;
        this.facade = facade;
    }

    /**
     * POST /api/reservations — création seule (verrou 5 min, tarification
     * serveur). Le paiement est confirmé séparément via
     * POST /reservations/{id}/paiement, qui délègue à la
     * {@link ReservationFacade} (pattern Facade).
     */
    @PostMapping("/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse creer(@Valid @RequestBody CreationReservationRequest request, Authentication authentication) {
        if (isAuthenticated(authentication)) {
            boolean client = isRole(authentication, "CLIENT");
            String name = client && authentication.getPrincipal() instanceof Jwt jwt ? jwt.getClaimAsString("name") : request.nom();
            String email = client ? authentication.getName() : request.email();
            request = new CreationReservationRequest(request.sessionId(), name, email,
                    request.age(), request.justificatifEtudiantValide(), request.seatIds(), authentication.getName());
        }
        return reservations.creer(request);
    }

    @GetMapping("/reservations/{id}")
    public ReservationResponse trouver(@PathVariable("id") Long id, Authentication authentication) {
        verifyOwner(id, authentication); return reservations.trouver(id);
    }

    @GetMapping("/reservations/{id}/historique")
    public List<ReservationHistoriqueResponse> historique(@PathVariable("id") Long id, Authentication authentication) {
        verifyOwner(id, authentication); return reservations.historique(id);
    }

    /**
     * POST /api/reservations/{id}/paiement — confirmation déléguée à la
     * {@link ReservationFacade} (réservation déjà existante, éventuellement
     * retentée après un refus initial du simulateur).
     */
    @PostMapping("/reservations/{id}/paiement")
    public PaiementResponse payer(@PathVariable("id") Long id, @Valid @RequestBody(required = false) ActionReservationRequest request, Authentication authentication) {
        verifyOwner(id, authentication);
        boolean accepter = request == null || request.simulerAcceptation() == null || request.simulerAcceptation();
        ReservationFacade.BilletResponse billet = facade.confirmerPaiement(id, actor(authentication, request), accepter);
        return new PaiementResponse(billet.paiement().id(), billet.reservation().id(), billet.paiement().montant(),
                billet.paiement().devise(), billet.paiement().statut(), billet.reservation().statut(),
                billet.paiement().payeLe(), billet.paiement().rembourseLe(), billet.paiement().reference());
    }

    @GetMapping("/reservations/{id}/paiement")
    public PaiementResponse resultatPaiement(@PathVariable("id") Long id, Authentication authentication) {
        verifyOwner(id, authentication);
        Paiement payment = paiements.trouver(id);
        ReservationResponse reservation = reservations.trouver(id);
        return paiementResponse(payment, reservation.statut());
    }

    @PostMapping("/reservations/{id}/annulation")
    public ReservationResponse annuler(@PathVariable("id") Long id, @Valid @RequestBody(required = false) ActionReservationRequest request, Authentication authentication) {
        verifyOwner(id, authentication);
        return reservations.annuler(id, actor(authentication, request));
    }

    @PostMapping("/reservations/{id}/remboursement")
    public ReservationResponse rembourser(@PathVariable("id") Long id, @Valid @RequestBody(required = false) ActionReservationRequest request, Authentication authentication) {
        verifyOwner(id, authentication);
        return reservations.rembourser(id, actor(authentication, request));
    }

    @GetMapping("/sessions/{sessionId}/sieges/disponibles")
    public List<SiegeDisponibleResponse> siegesDisponibles(@PathVariable("sessionId") Long sessionId) { return reservations.siegesDisponibles(sessionId); }

    @GetMapping("/sessions/{sessionId}/reservations")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ReservationResponse> reservationsDeSeance(@PathVariable("sessionId") Long sessionId) { return reservations.parSession(sessionId); }

    @GetMapping("/mes-reservations")
    public List<ReservationResponse> mesReservations(Authentication authentication) {
        if (!isAuthenticated(authentication)) throw new com.cinemamanager.exception.EntityNotFoundException("Authentification requise.");
        return reservations.parClient(authentication.getName());
    }

    @GetMapping("/admin/reservations")
    @PreAuthorize("hasAnyRole('ADMIN','EMPLOYEE')")
    public List<ReservationResponse> toutesReservations(@RequestParam(name = "recherche", required = false) String recherche,
            @RequestParam(name = "statut", required = false) String statut,
            @RequestParam(name = "debut", required = false) java.time.LocalDate debut,
            @RequestParam(name = "fin", required = false) java.time.LocalDate fin,
            @RequestParam(name = "filmId", required = false) Long filmId,
            @RequestParam(name = "sessionId", required = false) Long sessionId) {
        return reservations.toutesReservations(recherche, statut,
                debut == null ? null : debut.atStartOfDay(), fin == null ? null : fin.plusDays(1).atStartOfDay().minusNanos(1),
                filmId, sessionId);
    }

    private void verifyOwner(Long id, Authentication authentication) {
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) return;
        boolean staff = isRole(authentication, "ADMIN") || isRole(authentication, "EMPLOYEE");
        reservations.verifierAccesReservation(id, authentication.getName(), staff);
    }

    private static boolean isRole(Authentication authentication, String role) {
        return authentication != null && authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).anyMatch(authority -> authority.equals("ROLE_" + role));
    }

    private static String actor(Authentication authentication, ActionReservationRequest request) {
        return isAuthenticated(authentication) ? authentication.getName() : request == null ? null : request.acteur();
    }

    private static boolean isAuthenticated(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }

    private static PaiementResponse paiementResponse(Paiement payment, com.cinemamanager.model.StatutReservation reservationStatus) {
        return new PaiementResponse(payment.getId(), payment.getReservation().getId(), payment.getMontant(), "DT",
                payment.getStatut(), reservationStatus, payment.getPayeLe(), payment.getRembourseLe(), payment.getReference());
    }
}
