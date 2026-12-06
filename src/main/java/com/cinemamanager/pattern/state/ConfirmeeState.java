package com.cinemamanager.pattern.state;

import com.cinemamanager.exception.ReservationStateException;
import com.cinemamanager.model.Reservation;
import com.cinemamanager.model.StatutReservation;
import java.time.LocalDateTime;

public final class ConfirmeeState implements ReservationState {
    @Override public void annuler(Reservation reservation, LocalDateTime maintenant) {
        LocalDateTime limite = reservation.getSession().getDateTime().minusHours(1);
        if (maintenant.isAfter(limite)) throw new ReservationStateException("L'annulation doit être demandée au moins une heure avant la séance.");
        reservation.changerEtat(StatutReservation.ANNULEE);
    }
}
