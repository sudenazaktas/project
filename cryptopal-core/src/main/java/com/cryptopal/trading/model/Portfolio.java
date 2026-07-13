package com.cryptopal.trading.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Represents how much of a single cryptocurrency a user currently holds.
 * One row exists per (user, symbol) pair, enforced by a unique constraint,
 * so buying more of the same asset updates the row instead of adding a new one.
 */
@Entity
@Table(name = "portfolios", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "symbol"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Portfolio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Owner of this holding; foreign key to the users table. */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** Cryptocurrency ticker symbol, e.g. "BTC" or "ETH". */
    @Column(nullable = false, length = 10)
    private String symbol;

    /** Quantity of the asset held. Scale 8 supports fractional coins (satoshi-level precision). */
    @Column(nullable = false, precision = 18, scale = 8)
    private BigDecimal amount;
}
