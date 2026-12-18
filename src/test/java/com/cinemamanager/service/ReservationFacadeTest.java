package com.cinemamanager.service;

import com.cinemamanager.api.dto.CreationReservationRequest;
import com.cinemamanager.api.dto.PaiementResponse;
import com.cinemamanager.api.dto.ReservationResponse;
import com.cinemamanager.exception.PaiementRefuseException;
import com.cinemamanager.exception.ScheduleConflictException;
import com.cinemamanager.model.Paiement;
import com.cinemamanager.model.StatutPaiement;
import com.cinemamanager.model.StatutReservation;
import com.cinemamanager.model.Client;
import com.cinemamanager.model.FormatSeance;
import com.cinemamanager.model.Movie;
import com.cinemamanager.model.Reservation;
import com.cinemamanager.model.Room;
import com.cinemamanager.model.Seat;
import com.cinemamanager.model.Session;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires du pattern Facade : coordination ReservationService +
 * PaiementService.
 */
@ExtendWith(MockitoExtension.class)
class ReservationFacadeTest {

    @Mock
    ReservationService reservations;
    @Mock
    PaiementService paiements;

    private ReservationFacade facade() {
        return new ReservationFacade(reservations, paiements);
    }

    private static CreationReservationRequest request() {
        return new CreationReservationRequest(1L, "Client", "client@example.test", 30, false, List.of(5L), "TEST");
    }

    private static ReservationResponse reservation(StatutReservation statut) {
        return new ReservationResponse(42L, 1L, "Film", null, "Client", "client@example.test", 30, null,
                statut, StatutPaiement.PAYE, new BigDecimal("12.00"), "DT", null, null, List.of(), "Salle", "VF");
    }

    private static Paiement paiement(StatutPaiement statut) {
        Reservation reservation = reservationEntity();
        Paiement paiement = new Paiement(reservation, new BigDecimal("12.00"));
        if (statut == StatutPaiement.PAYE)
            paiement.accepter(java.time.LocalDateTime.now(), "SIM-1");
        else
            paiement.refuser();
        return paiement;
    }

    private static Reservation reservationEntity() {
        Room room = new Room(null, "Salle", 2, 2);
        Movie movie = new Movie(null, "Film", "Réalisateur", 90, "Drame", "Tout public",
                java.time.LocalDate.of(2020, 1, 1));
        Session session = new Session(null, movie, room, java.time.LocalDateTime.of(2030, 1, 2, 18, 0),
                FormatSeance.VF);
        Client client = new Client("Client", "client@example.test", 30, false);
        Seat seat = room.getSeats().get(0);
        return new Reservation(client, session, java.util.List.of(seat), new BigDecimal("12.00"),
                java.time.LocalDateTime.of(2030, 1, 1, 11, 0), java.time.LocalDateTime.of(2030, 1, 1, 12, 5));
    }

    @Test
    void deroulementNormalCreePuisConfirmeDansLeBonOrdre() {
        when(reservations.creer(any())).thenReturn(reservation(StatutReservation.EN_ATTENTE));
        when(reservations.payer(eq(42L), eq("TEST"), eq(true))).thenReturn(reservation(StatutReservation.CONFIRMEE));
        when(reservations.trouver(42L)).thenReturn(reservation(StatutReservation.CONFIRMEE));
        Paiement paiementAccepte = paiement(StatutPaiement.PAYE);
        when(paiements.trouver(42L)).thenReturn(paiementAccepte);

        ReservationFacade.BilletResponse billet = facade().reserverBillet(request(), true);

        assertEquals(StatutReservation.CONFIRMEE, billet.reservation().statut());
        assertEquals(StatutPaiement.PAYE, billet.paiement().statut());
        InOrder order = inOrder(reservations, paiements);
        order.verify(reservations).creer(any());
        order.verify(reservations).payer(42L, "TEST", true);
        order.verify(reservations).trouver(42L);
        order.verify(paiements).trouver(42L);
        verifyNoMoreInteractions(paiements);
    }

    @Test
    void placeIndisponiblePropageLeConflitEtNePaiementPas() {
        when(reservations.creer(any()))
                .thenThrow(new ScheduleConflictException("Un ou plusieurs sièges viennent d'être réservés."));

        assertThrows(ScheduleConflictException.class, () -> facade().reserverBillet(request(), true));
        verify(reservations, never()).payer(any(), any(), anyBoolean());
        verifyNoInteractions(paiements);
    }

    @Test
    void paiementRefusePropageLExceptionSansConfirmation() {
        when(reservations.creer(any())).thenReturn(reservation(StatutReservation.EN_ATTENTE));
        when(reservations.payer(eq(42L), eq("TEST"), eq(false)))
                .thenThrow(new PaiementRefuseException("Le paiement simulé a été refusé."));

        assertThrows(PaiementRefuseException.class, () -> facade().reserverBillet(request(), false));
        verify(reservations, never()).trouver(42L);
        verifyNoInteractions(paiements);
    }

    @Test
    void seanceAbsenteRemonteLErreurMetierOriginale() {
        when(reservations.creer(any()))
                .thenThrow(new com.cinemamanager.exception.EntityNotFoundException("Séance introuvable : 99"));

        assertThrows(com.cinemamanager.exception.EntityNotFoundException.class,
                () -> facade().reserverBillet(request(), true));
        verifyNoInteractions(paiements);
    }
}
