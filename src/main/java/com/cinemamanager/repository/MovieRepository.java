package com.cinemamanager.repository;

import com.cinemamanager.model.Movie;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MovieRepository extends JpaRepository<Movie, Long> {
    List<Movie> findByTitleContainingIgnoreCase(String title);
    boolean existsByTitleIgnoreCase(String title);
}
