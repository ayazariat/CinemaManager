package com.cinemamanager.pattern.observer;

import com.cinemamanager.model.StatutReservation;
import java.time.LocalDateTime;

public record ReservationEvenement(Long reservationId, StatutReservation ancienEtat,
                                   StatutReservation nouvelEtat, LocalDateTime dateTransition,
                                   String acteur) { }
