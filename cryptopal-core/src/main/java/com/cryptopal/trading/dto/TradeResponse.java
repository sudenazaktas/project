package com.cryptopal.trading.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Result of a successfully executed order, returned to the frontend so it can
 * update the balance display and portfolio view without an extra round trip.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TradeResponse {

    private String message;
    private String symbol;
    private String type;

    /** Crypto quantity that was traded. */
    private BigDecimal amount;

    /** Unit price the order was executed at. */
    private BigDecimal price;

    /** Fiat value of the order (amount * price). */
    private BigDecimal total;

    /** User's fiat balance after the trade settled. */
    private BigDecimal newBalance;

    /** User's remaining holding of this symbol after the trade. */
    private BigDecimal newHolding;
}
