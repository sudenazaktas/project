package com.cryptopal.auth.repository;

import com.cryptopal.auth.model.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    /**
     * Loads the user with a pessimistic write lock (SELECT ... FOR UPDATE).
     * Used by the trading module so that concurrent orders against the same
     * account serialize on the balance row instead of racing each other.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findWithLockById(Long id);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
}
