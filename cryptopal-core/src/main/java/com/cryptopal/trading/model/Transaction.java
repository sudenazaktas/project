package com.cryptopal.trading.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Immutable ledger entry recording a completed buy or sell order.
 * Rows are only ever inserted (never updated), forming the unalterable
 * transaction history required for auditing and AI context enrichment.
 */
@Entity
@Table(name = "transactions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {

    /** Discriminates the two possible order directions. */
    public enum Type { BUY, SELL }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** User who executed the order; foreign key to the users table. */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** Cryptocurrency ticker symbol involved in the trade. */
    @Column(nullable = false, length = 10)
    private String symbol;

    /** BUY or SELL, stored as a short string to match the VARCHAR(4) column. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 4)
    private Type type;

    /** Quantity of the crypto asset traded. */
    @Column(nullable = false, precision = 18, scale = 8)
    private BigDecimal amount;

    /** Unit market price (in USD) at the moment of execution. Scale 8 keeps
     *  the exact fill price of sub-dollar coins in the immutable ledger. */
    @Column(nullable = false, precision = 18, scale = 8)
    private BigDecimal price;

    /** Total fiat value of the order: amount * price, rounded to cents. */
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal total;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}
