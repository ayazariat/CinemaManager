package com.cinemamanager.pattern.state;

import com.cinemamanager.model.Reservation;
import com.cinemamanager.model.StatutReservation;
import com.cinemamanager.model.StatutPaiement;
import com.cinemamanager.exception.ReservationStateException;

public final class AnnuleeState implements ReservationState {
    @Override public void verifierRemboursement(Reservation reservation) {
        if (reservation.getStatutPaiement() != StatutPaiement.PAYE)
            throw new ReservationStateException("Une réservation annulée sans paiement ne peut pas être remboursée.");
    }
    @Override public void rembourser(Reservation reservation) {
        verifierRemboursement(reservation);
        reservation.changerEtat(StatutReservation.REMBOURSEE);
    }
}
