package com.cinemamanager.pattern.state;

import com.cinemamanager.model.Reservation;
import java.time.LocalDateTime;

/** Opérations permises par un état de réservation. */
public interface ReservationState {
    default void verifierPaiement(Reservation reservation, LocalDateTime maintenant) { throw ReservationStates.interdite(reservation, "payer"); }
    default void verifierRemboursement(Reservation reservation) { throw ReservationStates.interdite(reservation, "rembourser"); }
    default void confirmer(Reservation reservation, LocalDateTime maintenant) { throw ReservationStates.interdite(reservation, "payer"); }
    default void annuler(Reservation reservation, LocalDateTime maintenant) { throw ReservationStates.interdite(reservation, "annuler"); }
    default void rembourser(Reservation reservation) { throw ReservationStates.interdite(reservation, "rembourser"); }
    default void expirer(Reservation reservation) { throw ReservationStates.interdite(reservation, "expirer"); }
}
