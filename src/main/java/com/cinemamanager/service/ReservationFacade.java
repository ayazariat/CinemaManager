package com.cinemamanager.service;

import com.cinemamanager.api.dto.CreationReservationRequest;
import com.cinemamanager.api.dto.PaiementResponse;
import com.cinemamanager.api.dto.ReservationResponse;
import com.cinemamanager.model.Paiement;
import com.cinemamanager.model.StatutReservation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pattern Facade : point d'entrée unique du processus métier complet de
 * réservation.
 * <p>
 * La façade ne contient pas de logique métier : elle coordonne les services
 * spécialisés existants ({@link ReservationService}, {@link PaiementService})
 * pour offrir au contrôleur une opération de haut niveau
 * {@code reserverBillet(...)} qui enchaîne :
 * <ol>
 * <li>création de la réservation (vérifications séance / sièges / tarif /
 * verrou 5 min),</li>
 * <li>paiement simulé via le service de paiement,</li>
 * <li>confirmation de la réservation si le paiement est accepté.</li>
 * </ol>
 * En cas de refus du paiement simulé, la réservation reste en EN_ATTENTE
 * (comportement transactionnel existant préservé) et l'exception est
 * retransmise au contrôleur.
 * Les erreurs métier (séance introuvable, sièges occupés, réservation invalide)
 * remontent telles quelles depuis {@code ReservationService}.
 */
@Service
@Transactional
public class ReservationFacade {

    private final ReservationService reservations;
    private final PaiementService paiements;

    public ReservationFacade(ReservationService reservations, PaiementService paiements) {
        this.reservations = reservations;
        this.paiements = paiements;
    }

    /**
     * Réservation de haut niveau : création + paiement + confirmation en un seul
     * appel.
     *
     * @param request            données de réservation validées par le contrôleur
     * @param accepterSimulation false pour simuler un refus du prestataire
     * @return la réservation confirmée + le paiement associé (billet)
     */
    @Transactional
    public BilletResponse reserverBillet(CreationReservationRequest request, boolean accepterSimulation) {
        // 1-4 : existence de la séance, réservabilité, disponibilité des sièges,
        // calcul du tarif et verrou 5 minutes — entièrement délégués à
        // ReservationService.
        ReservationResponse reservation = reservations.creer(request);

        // 5-7 : paiement simulé puis confirmation si accepté (délégués à
        // ReservationService qui coordonne PaiementService et le pattern State).
        reservations.payer(reservation.id(), request.acteur(), accepterSimulation);
        ReservationResponse confirmee = reservations.trouver(reservation.id());
        Paiement paiement = paiements.trouver(reservation.id());

        if (confirmee.statut() != StatutReservation.CONFIRMEE) {
            throw new IllegalStateException("Le paiement est accepté mais la réservation n'est pas confirmée.");
        }
        return new BilletResponse(confirmee, paiementResponse(paiement));
    }

    /**
     * Confirmation d'une réservation déjà existante (après un éventuel refus
     * initial).
     */
    public BilletResponse confirmerPaiement(Long reservationId, String acteur, boolean accepterSimulation) {
        // Idempotence : une réservation déjà confirmée renvoie simplement son état
        // consolidé au lieu de lever une erreur (utile après un paiement immédiat).
        ReservationResponse existante = reservations.trouver(reservationId);
        if (existante.statut() == StatutReservation.CONFIRMEE) {
            Paiement dejaPaye = paiements.trouver(reservationId);
            if (dejaPaye.getStatut() == com.cinemamanager.model.StatutPaiement.PAYE) {
                return new BilletResponse(existante, paiementResponse(dejaPaye));
            }
        }
        reservations.payer(reservationId, acteur, accepterSimulation);
        ReservationResponse confirmee = reservations.trouver(reservationId);
        return new BilletResponse(confirmee, paiementResponse(paiements.trouver(reservationId)));
    }

    /** Lecture du billet d'une réservation existante (délégation simple). */
    public ReservationResponse billet(Long reservationId) {
        return reservations.trouver(reservationId);
    }

    private PaiementResponse paiementResponse(Paiement payment) {
        return new PaiementResponse(payment.getId(), payment.getReservation().getId(), payment.getMontant(),
                "DT", payment.getStatut(), payment.getReservation().getStatut(),
                payment.getPayeLe(), payment.getRembourseLe(), payment.getReference());
    }

    /**
     * Résultat retourné au contrôleur : la réservation confirmée + le paiement
     * associé.
     */
    public record BilletResponse(ReservationResponse reservation, PaiementResponse paiement) {
    }
}
