package com.cryptopal.trading.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Aggregated snapshot of a user's wallet: fiat balance plus every crypto
 * holding valued at the latest cached market price.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PortfolioResponse {

    private String username;

    /** Fiat (USD) balance available for new buy orders. */
    private BigDecimal balance;

    private List<Holding> holdings;

    /** Total portfolio worth: fiat balance + market value of all holdings. */
    private BigDecimal totalValue;

    /** One crypto position enriched with its current market valuation. */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Holding {
        private String symbol;
        private BigDecimal amount;
        /** Latest price pulled from the Redis cache; may be null if not yet ticked. */
        private BigDecimal currentPrice;
        /** amount * currentPrice, rounded to cents. */
        private BigDecimal value;
    }
}
