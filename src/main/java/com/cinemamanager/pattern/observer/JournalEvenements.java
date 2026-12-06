package com.cinemamanager.pattern.observer;

import com.cinemamanager.model.ReservationHistorique;
import com.cinemamanager.repository.ReservationHistoriqueRepository;
import com.cinemamanager.repository.ReservationRepository;
import org.springframework.stereotype.Component;

@Component
public class JournalEvenements implements ReservationObserver {
    private final ReservationRepository reservations;
    private final ReservationHistoriqueRepository historique;
    public JournalEvenements(ReservationRepository reservations, ReservationHistoriqueRepository historique) {
        this.reservations = reservations;
        this.historique = historique;
    }
    @Override public void onReservationChanged(ReservationEvenement event) {
        var reservation = reservations.getReferenceById(event.reservationId());
        historique.save(new ReservationHistorique(reservation, event.ancienEtat(), event.nouvelEtat(), event.dateTransition(), event.acteur()));
    }
}
