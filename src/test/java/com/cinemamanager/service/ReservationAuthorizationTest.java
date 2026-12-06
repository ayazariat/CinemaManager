package com.cinemamanager.service;

import com.cinemamanager.exception.ReservationStateException;
import com.cinemamanager.model.*;
import com.cinemamanager.pattern.observer.ReservationNotifier;
import com.cinemamanager.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservationAuthorizationTest {
    @Mock ReservationRepository reservations;
    @Mock ReservationHistoriqueRepository history;
    @Mock SessionRepository sessions;
    @Mock ClientRepository clients;
    @Mock CatalogueService catalogue;
    @Mock PaiementService payments;
    @Mock ReservationNotifier notifier;

    private ReservationService service() {
        return new ReservationService(reservations, history, sessions, clients, catalogue, payments, notifier,
                Clock.fixed(LocalDateTime.of(2030, 1, 1, 12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    @Test void reservationAnnuleeEstRefuseeAvantToutAppelAuPrestataireDePaiement() {
        Reservation reservation = reservation();
        reservation.annuler(LocalDateTime.of(2030, 1, 1, 11, 59));
        when(reservations.findForUpdateById(isNull())).thenReturn(Optional.of(reservation));

        assertThrows(ReservationStateException.class, () -> service().payer(null, "TEST"));
        verifyNoInteractions(payments);
    }

    @Test void remboursementSansPaiementEstRefuseAvantLePrestataire() {
        Reservation reservation = reservation();
        reservation.annuler(LocalDateTime.of(2030, 1, 1, 11, 59));
        when(reservations.findForUpdateById(isNull())).thenReturn(Optional.of(reservation));

        assertThrows(ReservationStateException.class, () -> service().rembourser(null, "TEST"));
        verifyNoInteractions(payments);
    }

    private static Reservation reservation() {
        Room room = new Room(null, "Salle", 1, 1);
        Movie movie = new Movie(null, "Film", "Réalisateur", 90, "Drame", "Tout public", LocalDate.of(2020, 1, 1));
        Session session = new Session(null, movie, room, LocalDateTime.of(2030, 1, 2, 18, 0), FormatSeance.VF);
        Client client = new Client("Client", "client@example.test", 30, false);
        return new Reservation(client, session, List.of(room.getSeats().get(0)), new BigDecimal("9.00"),
                LocalDateTime.of(2030, 1, 1, 11, 0), LocalDateTime.of(2030, 1, 1, 12, 5));
    }
}
