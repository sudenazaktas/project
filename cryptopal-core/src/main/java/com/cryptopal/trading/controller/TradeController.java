package com.cryptopal.trading.controller;

import com.cryptopal.trading.dto.PortfolioResponse;
import com.cryptopal.trading.dto.TradeRequest;
import com.cryptopal.trading.dto.TradeResponse;
import com.cryptopal.trading.model.Transaction;
import com.cryptopal.trading.service.TradeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST gateway for the Trading and Portfolio module.
 *
 * All endpoints here are protected: the AuthInterceptor validates the session
 * token against Redis and stores the resolved user id in the "userId" request
 * attribute, which is injected into each handler below.
 */
@RestController
@RequestMapping("/api/trading")
@Tag(name = "Trading", description = "Buy/sell orders, portfolio, and transaction history")
@RequiredArgsConstructor
public class TradeController {

    private final TradeService tradeService;

    @PostMapping("/buy")
    @Operation(summary = "Execute a buy order", description = "Deducts fiat balance and credits the crypto holding at the latest market price")
    public ResponseEntity<TradeResponse> buy(@RequestAttribute("userId") Long userId,
                                             @Valid @RequestBody TradeRequest request) {
        return ResponseEntity.ok(tradeService.buy(userId, request));
    }

    @PostMapping("/sell")
    @Operation(summary = "Execute a sell order", description = "Deducts the crypto holding and credits the fiat equivalent at the latest market price")
    public ResponseEntity<TradeResponse> sell(@RequestAttribute("userId") Long userId,
                                              @Valid @RequestBody TradeRequest request) {
        return ResponseEntity.ok(tradeService.sell(userId, request));
    }

    @GetMapping("/portfolio")
    @Operation(summary = "Get portfolio", description = "Returns fiat balance and all crypto holdings valued at current prices")
    public ResponseEntity<PortfolioResponse> getPortfolio(@RequestAttribute("userId") Long userId) {
        return ResponseEntity.ok(tradeService.getPortfolio(userId));
    }

    @GetMapping("/history")
    @Operation(summary = "Get transaction history", description = "Returns all completed orders of the authenticated user, newest first")
    public ResponseEntity<List<Transaction>> getHistory(@RequestAttribute("userId") Long userId) {
        return ResponseEntity.ok(tradeService.getTransactionHistory(userId));
    }
}
