package com.cinemamanager.service;

import com.cinemamanager.exception.PaiementRefuseException;
import com.cinemamanager.model.*;
import com.cinemamanager.repository.PaiementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaiementServiceTest {
    @Mock PaiementRepository paiements;
    @Mock PaiementProcessor processor;

    private PaiementService service() {
        return new PaiementService(paiements, processor,
                Clock.fixed(Instant.parse("2030-01-01T12:00:00Z"), ZoneOffset.UTC));
    }

    @Test void paiementRefuseResteRefuseEtNeConfirmePasLaReservation() {
        Reservation reservation = reservation();
        when(paiements.findByReservation_Id(isNull())).thenReturn(Optional.empty());
        when(processor.encaisser(new BigDecimal("9.00"))).thenReturn(false);
        when(paiements.saveAndFlush(any(Paiement.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThrows(PaiementRefuseException.class, () -> service().payer(reservation));

        assertEquals(StatutReservation.EN_ATTENTE, reservation.getStatut());
        ArgumentCaptor<Paiement> captor = ArgumentCaptor.forClass(Paiement.class);
        verify(paiements).saveAndFlush(captor.capture());
        assertEquals(StatutPaiement.REFUSE, captor.getValue().getStatut());
    }

    @Test void echecDeRemboursementPeutEtreRetente() {
        Reservation reservation = reservation();
        Paiement paiement = new Paiement(reservation, new BigDecimal("9.00"));
        paiement.accepter(LocalDateTime.of(2030, 1, 1, 11, 0), "SIM-TEST");
        when(paiements.findByReservation_Id(isNull())).thenReturn(Optional.of(paiement));
        when(processor.rembourser(new BigDecimal("9.00"))).thenReturn(false, true);
        when(paiements.saveAndFlush(any(Paiement.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThrows(PaiementRefuseException.class, () -> service().rembourser(reservation));
        assertEquals(StatutPaiement.PAYE, paiement.getStatut());
        assertEquals(StatutPaiement.REMBOURSE, service().rembourser(reservation).getStatut());
    }

    private static Reservation reservation() {
        Room room = new Room(null, "Salle test", 1, 1);
        Movie movie = new Movie(null, "Film", "Réalisateur", 90, "Drame", "Tout public", LocalDate.of(2020, 1, 1));
        Session session = new Session(null, movie, room, LocalDateTime.of(2030, 1, 2, 18, 0), FormatSeance.VF);
        Client client = new Client("Client", "client@example.test", 30, false);
        return new Reservation(client, session, List.of(room.getSeats().get(0)), new BigDecimal("9.00"),
                LocalDateTime.of(2030, 1, 1, 11, 0), LocalDateTime.of(2030, 1, 1, 11, 5));
    }
}
