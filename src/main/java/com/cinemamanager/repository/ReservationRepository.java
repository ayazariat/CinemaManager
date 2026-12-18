package com.cinemamanager.repository;

import com.cinemamanager.model.Reservation;
import com.cinemamanager.model.StatutReservation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reservation r where r.id = :id")
    Optional<Reservation> findForUpdateById(@Param("id") Long id);

    @EntityGraph(attributePaths = {"client", "session.movie", "session.room", "seats"})
    List<Reservation> findBySession_IdAndStatutIn(Long sessionId, Collection<StatutReservation> statuts);

    @EntityGraph(attributePaths = {"client", "session.movie", "session.room", "seats"})
    List<Reservation> findBySession_Id(Long sessionId);

    @EntityGraph(attributePaths = {"client", "session.movie", "session.room", "seats"})
    Optional<Reservation> findDetailsById(Long id);

    @EntityGraph(attributePaths = {"client", "session.movie", "session.room", "seats"})
    List<Reservation> findAllByOrderByCreeLeDesc();

    @Query("select r.id from Reservation r where r.statut = :statut and r.expireLe <= :now")
    List<Long> findExpiredIds(@Param("statut") StatutReservation statut, @Param("now") LocalDateTime now);

    long countByStatut(StatutReservation statut);
    boolean existsBySession_IdAndStatutIn(Long sessionId, java.util.Collection<StatutReservation> statuts);

    @Query("select count(r) from Reservation r where lower(r.client.email) = lower(:email)")
    long countByClientEmail(@Param("email") String email);
}
