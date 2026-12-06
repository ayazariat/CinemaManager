package com.cinemamanager.pattern;

import com.cinemamanager.exception.ReservationStateException;
import com.cinemamanager.model.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ReservationStateTest {
    @Test void appliqueLeCycleAttenteConfirmeeAnnuleeRemboursee() {
        LocalDateTime start = LocalDateTime.of(2030, 5, 1, 18, 0);
        Reservation reservation = reservation(start, start.minusHours(1));
        reservation.confirmer(start.minusHours(2));
        assertEquals(StatutReservation.CONFIRMEE, reservation.getStatut());
        assertNull(reservation.getExpireLe());
        reservation.setStatutPaiement(StatutPaiement.PAYE);
        reservation.annuler(start.minusHours(1));
        assertEquals(StatutReservation.ANNULEE, reservation.getStatut());
        reservation.rembourser();
        assertEquals(StatutReservation.REMBOURSEE, reservation.getStatut());
    }

    @Test void interditPaiementApresExpirationEtTransitionsIllégales() {
        LocalDateTime start = LocalDateTime.of(2030, 5, 1, 18, 0);
        Reservation reservation = reservation(start, start.minusHours(3));
        assertThrows(ReservationStateException.class, () -> reservation.confirmer(start.minusHours(2)));
        assertThrows(ReservationStateException.class, reservation::rembourser);
        reservation.expirer();
        assertEquals(StatutReservation.EXPIREE, reservation.getStatut());
        assertThrows(ReservationStateException.class, () -> reservation.confirmer(start.minusHours(2)));
    }

    @Test void refuseAnnulationTropProcheEtRemboursementSansPaiement() {
        LocalDateTime start = LocalDateTime.of(2030, 5, 1, 18, 0);
        Reservation reservation = reservation(start, start.minusHours(1));
        reservation.confirmer(start.minusHours(2));
        reservation.setStatutPaiement(StatutPaiement.PAYE);
        assertThrows(ReservationStateException.class, () -> reservation.annuler(start.minusMinutes(59)));
        assertEquals(StatutReservation.CONFIRMEE, reservation.getStatut());

        Reservation pending = reservation(start, start.minusHours(1));
        pending.annuler(start.minusHours(2));
        assertThrows(ReservationStateException.class, pending::rembourser);
    }

    @Test void rembourseUneSeuleFois() {
        LocalDateTime start = LocalDateTime.of(2030, 5, 1, 18, 0);
        Reservation reservation = reservation(start, start.minusHours(1));
        reservation.confirmer(start.minusHours(2));
        reservation.setStatutPaiement(StatutPaiement.PAYE);
        reservation.annuler(start.minusHours(2));
        reservation.rembourser();
        assertThrows(ReservationStateException.class, reservation::rembourser);
    }

    private Reservation reservation(LocalDateTime start, LocalDateTime expiration) {
        Room room = new Room(null, "Salle", 1, 1);
        Seat seat = room.getSeats().get(0);
        Movie movie = new Movie(null, "Film", "Réalisateur", 90, "Drame", "Tout public", LocalDate.of(2020, 1, 1));
        Session session = new Session(null, movie, room, start, FormatSeance.VF);
        Client client = new Client("Client", "client@example.test", 30, false);
        return new Reservation(client, session, List.of(seat), new BigDecimal("9.00"), expiration.minusMinutes(1), expiration);
    }
}
