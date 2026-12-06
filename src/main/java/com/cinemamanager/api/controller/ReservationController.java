package com.cinemamanager.api.controller;

import com.cinemamanager.api.dto.*;
import com.cinemamanager.model.Paiement;
import com.cinemamanager.model.Reservation;
import com.cinemamanager.service.PaiementService;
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
    public ReservationController(ReservationService reservations, PaiementService paiements) {
        this.reservations = reservations;
        this.paiements = paiements;
    }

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
    public ReservationResponse trouver(@PathVariable Long id, Authentication authentication) {
        verifyOwner(id, authentication); return reservations.trouver(id);
    }

    @GetMapping("/reservations/{id}/historique")
    public List<ReservationHistoriqueResponse> historique(@PathVariable Long id, Authentication authentication) {
        verifyOwner(id, authentication); return reservations.historique(id);
    }

    @PostMapping("/reservations/{id}/paiement")
    public PaiementResponse payer(@PathVariable Long id, @Valid @RequestBody(required = false) ActionReservationRequest request, Authentication authentication) {
        verifyOwner(id, authentication);
        ReservationResponse reservation = reservations.payer(id, actor(authentication, request));
        return paiementResponse(paiements.trouver(id), reservation.statut());
    }

    @GetMapping("/reservations/{id}/paiement")
    public PaiementResponse resultatPaiement(@PathVariable Long id, Authentication authentication) {
        verifyOwner(id, authentication);
        Paiement payment = paiements.trouver(id);
        ReservationResponse reservation = reservations.trouver(id);
        return paiementResponse(payment, reservation.statut());
    }

    @PostMapping("/reservations/{id}/annulation")
    public ReservationResponse annuler(@PathVariable Long id, @Valid @RequestBody(required = false) ActionReservationRequest request, Authentication authentication) {
        verifyOwner(id, authentication);
        return reservations.annuler(id, actor(authentication, request));
    }

    @PostMapping("/reservations/{id}/remboursement")
    public ReservationResponse rembourser(@PathVariable Long id, @Valid @RequestBody(required = false) ActionReservationRequest request, Authentication authentication) {
        verifyOwner(id, authentication);
        return reservations.rembourser(id, actor(authentication, request));
    }

    @GetMapping("/sessions/{sessionId}/sieges/disponibles")
    public List<SiegeDisponibleResponse> siegesDisponibles(@PathVariable Long sessionId) { return reservations.siegesDisponibles(sessionId); }

    @GetMapping("/sessions/{sessionId}/reservations")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ReservationResponse> reservationsDeSeance(@PathVariable Long sessionId) { return reservations.parSession(sessionId); }

    @GetMapping("/admin/reservations")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ReservationResponse> toutesReservations(@RequestParam(required = false) String recherche,
            @RequestParam(required = false) String statut,
            @RequestParam(required = false) java.time.LocalDate debut,
            @RequestParam(required = false) java.time.LocalDate fin) {
        return reservations.toutesReservations(recherche, statut,
                debut == null ? null : debut.atStartOfDay(), fin == null ? null : fin.plusDays(1).atStartOfDay().minusNanos(1));
    }

    private void verifyOwner(Long id, Authentication authentication) {
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) return;
        reservations.verifierAccesReservation(id, authentication.getName(), isRole(authentication, "ADMIN"));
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
