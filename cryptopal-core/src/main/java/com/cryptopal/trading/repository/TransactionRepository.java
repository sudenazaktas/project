package com.cryptopal.trading.repository;

import com.cryptopal.trading.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    /** Full trade history of a user, newest first. */
    List<Transaction> findByUserIdOrderByCreatedAtDesc(Long userId);

    /** Most recent trades only — used to keep the AI prompt context compact. */
    List<Transaction> findTop10ByUserIdOrderByCreatedAtDesc(Long userId);
}
