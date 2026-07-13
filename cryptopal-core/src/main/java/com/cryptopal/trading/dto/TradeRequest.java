package com.cryptopal.trading.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * Payload sent by the frontend trade modal when the user clicks "Execute Order".
 * The same shape is used for both buy and sell; the direction is determined
 * by the endpoint the request is posted to.
 */
@Data
public class TradeRequest {

    @NotBlank(message = "Symbol is required")
    private String symbol;

    /** Quantity of the crypto asset to trade (not the fiat amount). */
    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.00000001", message = "Amount must be greater than zero")
    private BigDecimal amount;
}
