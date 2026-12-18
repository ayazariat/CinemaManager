package com.cinemamanager.service;

import com.cinemamanager.exception.PaiementRefuseException;
import com.cinemamanager.model.Paiement;
import com.cinemamanager.model.Reservation;
import com.cinemamanager.model.StatutPaiement;
import com.cinemamanager.repository.PaiementRepository;
import org.springframework.stereotype.Service;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class PaiementService {
    private final PaiementRepository paiements;
    private final PaiementProcessor processor;
    private final Clock clock;

    public PaiementService(PaiementRepository paiements, PaiementProcessor processor, Clock clock) {
        this.paiements = paiements;
        this.processor = processor;
        this.clock = clock;
    }

    public Paiement payer(Reservation reservation) { return payer(reservation, true); }

    public Paiement payer(Reservation reservation, boolean accepterSimulation) {
        Paiement paiement = paiements.findByReservation_Id(reservation.getId())
                .orElseGet(() -> new Paiement(reservation, reservation.getMontantTotal()));
        if (paiement.getStatut() == StatutPaiement.PAYE || paiement.getStatut() == StatutPaiement.REMBOURSE)
            throw new PaiementRefuseException("Cette réservation possède déjà un paiement traité.");
        if (!accepterSimulation || !processor.encaisser(reservation.getMontantTotal())) {
            paiement.refuser();
            paiements.saveAndFlush(paiement);
            throw new PaiementRefuseException("Le paiement simulé a été refusé. La réservation reste en attente.");
        }
        paiement.accepter(LocalDateTime.now(clock), "SIM-" + UUID.randomUUID());
        return paiements.saveAndFlush(paiement);
    }

    public Paiement rembourser(Reservation reservation) {
        Paiement paiement = paiements.findByReservation_Id(reservation.getId())
                .orElseThrow(() -> new PaiementRefuseException("Aucun paiement à rembourser pour cette réservation."));
        if (paiement.getStatut() == StatutPaiement.REMBOURSE)
            throw new PaiementRefuseException("Ce paiement a déjà été remboursé.");
        if (paiement.getStatut() != StatutPaiement.PAYE)
            throw new PaiementRefuseException("Seul un paiement confirmé peut être remboursé.");
        if (!processor.rembourser(paiement.getMontant()))
            throw new PaiementRefuseException("Le remboursement simulé a échoué; la réservation reste annulée.");
        paiement.rembourser(LocalDateTime.now(clock));
        return paiements.saveAndFlush(paiement);
    }

    public Paiement trouver(Long reservationId) {
        return paiements.findByReservation_Id(reservationId)
                .orElseThrow(() -> new com.cinemamanager.exception.EntityNotFoundException("Aucun paiement n'est associé à cette réservation."));
    }
}
