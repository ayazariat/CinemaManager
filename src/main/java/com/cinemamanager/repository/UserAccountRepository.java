package com.cinemamanager.repository;

import com.cinemamanager.model.AccountRole;
import com.cinemamanager.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    @Query("select count(u) from UserAccount u where u.role = :role and (u.enabled is null or u.enabled = true)")
    long countActiveByRole(@Param("role") AccountRole role);
}
