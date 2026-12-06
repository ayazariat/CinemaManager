package com.cinemamanager.pattern.observer;

import com.cinemamanager.model.StatutReservation;
import com.cinemamanager.repository.ReservationRepository;
import org.springframework.stereotype.Component;

/** Libère les associations de sièges après annulation ou expiration validée. */
@Component
public class GestionnaireSieges implements ReservationObserver {
    private final ReservationRepository reservations;
    public GestionnaireSieges(ReservationRepository reservations) { this.reservations = reservations; }
    @Override public void onReservationChanged(ReservationEvenement event) {
        if (event.nouvelEtat() != StatutReservation.ANNULEE
                && event.nouvelEtat() != StatutReservation.REMBOURSEE
                && event.nouvelEtat() != StatutReservation.EXPIREE) return;
        reservations.findById(event.reservationId()).ifPresent(reservation -> {
            if (event.nouvelEtat() == StatutReservation.ANNULEE
                    && reservation.getStatutPaiement() == com.cinemamanager.model.StatutPaiement.PAYE) return;
            reservation.libererSieges();
            reservations.save(reservation);
        });
    }
}
