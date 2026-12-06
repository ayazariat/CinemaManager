package com.cinemamanager;

import com.cinemamanager.pattern.factory.*;
import com.cinemamanager.model.*;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class CinemaManagerTest {
    private Movie movie() { return new Movie(1L, "Interstellar", "Christopher Nolan", 169, "Science-fiction", "Tous publics", LocalDate.of(2014, 11, 5)); }
    private Room room() { return new Room(1L, "Salle IMAX", 8, 12); }
    @Test void calculatesRoomCapacityFromItsSeats() {
        assertEquals(96, room().getCapacity());
        assertEquals(96, room().getSeats().size());
        assertThrows(IllegalArgumentException.class, () -> new Room(2L, "Invalide", 0, 12));
    }
    @Test void factoriesCreateConcreteSessionsWithTheirFormatsAndIntermission() {
        LocalDateTime start = LocalDateTime.of(2026, 11, 22, 18, 0);
        Session vf = new VFSessionFactory().createSession(movie(), room(), start);
        Session vo = new VOSessionFactory().createSession(movie(), room(), start);
        Session threeD = new ThreeDSessionFactory().createSession(movie(), room(), start);
        assertEquals(FormatSeance.VF, vf.getFormat());
        assertEquals(FormatSeance.VO, vo.getFormat());
        assertEquals(FormatSeance.FORMAT_3D, threeD.getFormat());
        assertEquals(start.plusMinutes(184), vf.calculerHeureFin());
        assertEquals(96, vf.getCapacity());
        assertEquals(96, vf.getPlacesLibres());
        assertEquals(0, vf.getPlacesOccupees());
    }
}
