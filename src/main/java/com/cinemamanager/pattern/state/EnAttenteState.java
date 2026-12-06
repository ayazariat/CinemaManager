package com.cinemamanager.pattern.state;

import com.cinemamanager.exception.ReservationStateException;
import com.cinemamanager.model.Reservation;
import com.cinemamanager.model.StatutReservation;
import java.time.LocalDateTime;

public final class EnAttenteState implements ReservationState {
    @Override public void verifierPaiement(Reservation reservation, LocalDateTime maintenant) {
        if (reservation.getExpireLe() == null || !maintenant.isBefore(reservation.getExpireLe()))
            throw new ReservationStateException("Le verrouillage des sièges a expiré; recréez la réservation.");
    }
    @Override public void confirmer(Reservation reservation, LocalDateTime maintenant) {
        verifierPaiement(reservation, maintenant);
        reservation.changerEtat(StatutReservation.CONFIRMEE);
        reservation.prolongerVerrou(null);
    }
    @Override public void annuler(Reservation reservation, LocalDateTime maintenant) {
        reservation.changerEtat(StatutReservation.ANNULEE);
        reservation.prolongerVerrou(null);
    }
    @Override public void expirer(Reservation reservation) {
        reservation.changerEtat(StatutReservation.EXPIREE);
        reservation.prolongerVerrou(null);
    }
}
