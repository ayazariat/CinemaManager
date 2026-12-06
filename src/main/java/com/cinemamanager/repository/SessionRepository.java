package com.cinemamanager.repository;

import com.cinemamanager.model.Session;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.EntityGraph;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SessionRepository extends JpaRepository<Session, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Session s where s.id = :id")
    Optional<Session> findForReservationById(@Param("id") Long id);
    @Override
    @EntityGraph(attributePaths = {"movie", "room", "room.seats"})
    List<Session> findAll();
    @Override
    @EntityGraph(attributePaths = {"movie", "room", "room.seats"})
    Optional<Session> findById(Long id);
    boolean existsByMovie_Id(Long movieId);
    boolean existsByMovie_IdAndDateTimeAfter(Long movieId, LocalDateTime dateTime);
    boolean existsByRoom_Id(Long roomId);
    @EntityGraph(attributePaths = {"movie", "room", "room.seats"})
    List<Session> findByMovie_Id(Long movieId);
    @EntityGraph(attributePaths = {"movie", "room", "room.seats"})
    List<Session> findByRoom_Id(Long roomId);
    @EntityGraph(attributePaths = {"movie", "room", "room.seats"})
    List<Session> findByDateTimeGreaterThanEqualAndDateTimeLessThan(LocalDateTime from, LocalDateTime until);
}
