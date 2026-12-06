package com.cinemamanager.service;

import com.cinemamanager.model.StatutReservation;
import com.cinemamanager.repository.ReservationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.Clock;
import java.time.LocalDateTime;

@Component
public class ReservationExpirationScheduler {
    private static final Logger log = LoggerFactory.getLogger(ReservationExpirationScheduler.class);
    private final ReservationRepository reservations;
    private final ReservationService service;
    private final Clock clock;

    public ReservationExpirationScheduler(ReservationRepository reservations, ReservationService service, Clock clock) {
        this.reservations = reservations;
        this.service = service;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${cinema.reservations.expiration-poll-ms:30000}")
    public void expirerVerrousPerimes() {
        for (Long id : reservations.findExpiredIds(StatutReservation.EN_ATTENTE, LocalDateTime.now(clock))) {
            try { service.expirer(id); }
            catch (RuntimeException exception) { log.warn("Échec de l'expiration de la réservation {}: {}", id, exception.getMessage()); }
        }
    }
}
