package com.cinemamanager.api.dto;

import com.cinemamanager.model.StatutReservation;
import java.time.LocalDateTime;

public record ReservationHistoriqueResponse(Long id, Long reservationId, StatutReservation ancienEtat,
                                             StatutReservation nouvelEtat, LocalDateTime dateTransition,
                                             String acteur) { }
