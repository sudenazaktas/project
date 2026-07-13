package com.cryptopal.market.controller;

import com.cryptopal.market.model.PriceHistory;
import com.cryptopal.market.service.MarketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Public REST gateway for the Market Data module.
 *
 * Price reads are served exclusively from the Redis cache (never PostgreSQL)
 * to guarantee low-latency responses for the frontend polling loop, as
 * required by the spec. These endpoints are intentionally left outside the
 * auth interceptor so the market overview works without a session.
 */
@RestController
@RequestMapping("/api/market")
@Tag(name = "Market Data", description = "Real-time cryptocurrency prices and historical snapshots")
@RequiredArgsConstructor
public class MarketController {

    private final MarketService marketService;

    @GetMapping("/prices")
    @Operation(summary = "Get all current prices", description = "Latest price of every supported symbol, read directly from Redis")
    public ResponseEntity<Map<String, BigDecimal>> getAllPrices() {
        return ResponseEntity.ok(marketService.getLatestPrices());
    }

    @GetMapping("/prices/history")
    @Operation(summary = "Get price history", description = "Persisted price snapshots; pass ?symbol=BTC for a single asset or omit for the last hour of all assets")
    public ResponseEntity<List<PriceHistory>> getPriceHistory(@RequestParam(required = false) String symbol) {
        return ResponseEntity.ok(marketService.getPriceHistory(symbol));
    }

    @GetMapping("/prices/{symbol}")
    @Operation(summary = "Get a single price", description = "Latest cached price for one symbol, e.g. BTC")
    public ResponseEntity<Map<String, BigDecimal>> getPrice(@PathVariable String symbol) {
        BigDecimal price = marketService.getPriceForSymbol(symbol);
        if (price == null) {
            // Unknown symbol or the cache has not been primed yet.
            throw new RuntimeException("No market price available for symbol: " + symbol.toUpperCase());
        }
        return ResponseEntity.ok(Map.of(symbol.toUpperCase(), price));
    }
}
