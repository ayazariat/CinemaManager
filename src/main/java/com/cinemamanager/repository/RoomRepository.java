package com.cinemamanager.repository;

import com.cinemamanager.model.Room;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {
    @Override @EntityGraph(attributePaths = "seats")
    java.util.List<Room> findAll();
    @Override @EntityGraph(attributePaths = "seats")
    java.util.Optional<Room> findById(Long id);
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = "seats")
    @Query("select r from Room r where r.id = :id")
    Optional<Room> findForUpdateById(@Param("id") Long id);
}
