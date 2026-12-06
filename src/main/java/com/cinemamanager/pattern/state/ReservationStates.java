package com.cinemamanager.pattern.state;

import com.cinemamanager.exception.ReservationStateException;
import com.cinemamanager.model.Reservation;
import com.cinemamanager.model.StatutReservation;
import java.util.Map;

/** Résolution des états sans switch centralisé dans les services. */
public final class ReservationStates {
    private static final Map<StatutReservation, ReservationState> ETATS = Map.of(
            StatutReservation.EN_ATTENTE, new EnAttenteState(),
            StatutReservation.CONFIRMEE, new ConfirmeeState(),
            StatutReservation.ANNULEE, new AnnuleeState(),
            StatutReservation.REMBOURSEE, new RembourseeState(),
            StatutReservation.EXPIREE, new ExpireeState());
    private ReservationStates() { }
    public static ReservationState pour(StatutReservation statut) {
        ReservationState state = ETATS.get(statut);
        if (state == null) throw new IllegalArgumentException("Statut de réservation inconnu : " + statut);
        return state;
    }
    static ReservationStateException interdite(Reservation reservation, String operation) {
        return new ReservationStateException("Impossible de " + operation + " une réservation au statut " + reservation.getStatut() + ".");
    }
}
