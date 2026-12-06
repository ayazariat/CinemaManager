package com.cinemamanager.repository;

import com.cinemamanager.model.ReservationHistorique;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReservationHistoriqueRepository extends JpaRepository<ReservationHistorique, Long> {
    List<ReservationHistorique> findByReservation_IdOrderByDateTransitionAscIdAsc(Long reservationId);
}
