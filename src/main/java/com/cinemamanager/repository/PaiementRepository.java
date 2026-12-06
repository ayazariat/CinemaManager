package com.cinemamanager.repository;

import com.cinemamanager.model.Paiement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PaiementRepository extends JpaRepository<Paiement, Long> {
    Optional<Paiement> findByReservation_Id(Long reservationId);
}
