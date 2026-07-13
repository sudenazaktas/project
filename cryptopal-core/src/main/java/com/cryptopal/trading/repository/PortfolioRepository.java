package com.cryptopal.trading.repository;

import com.cryptopal.trading.model.Portfolio;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PortfolioRepository extends JpaRepository<Portfolio, Long> {

    /** All holdings of a user, used to render the portfolio screen. */
    List<Portfolio> findByUserId(Long userId);

    /**
     * Single holding row locked with a pessimistic write lock (SELECT ... FOR UPDATE).
     * Prevents two concurrent sell orders from both passing the balance check
     * before either one is committed.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Portfolio> findByUserIdAndSymbol(Long userId, String symbol);
}
