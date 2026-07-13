package com.cryptopal.market.provider;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class TickerEngine implements CryptoDataProvider {

    private static final Map<String, BigDecimal> BASE_PRICES;

    static {
        BASE_PRICES = new HashMap<>();
        BASE_PRICES.put("BTC", new BigDecimal("67500.00"));
        BASE_PRICES.put("ETH", new BigDecimal("3750.00"));
        BASE_PRICES.put("BNB", new BigDecimal("610.00"));
        BASE_PRICES.put("SOL", new BigDecimal("175.00"));
        BASE_PRICES.put("ADA", new BigDecimal("0.45"));
        BASE_PRICES.put("XRP", new BigDecimal("0.52"));
        BASE_PRICES.put("DOGE", new BigDecimal("0.12"));
        BASE_PRICES.put("DOT", new BigDecimal("7.50"));
        BASE_PRICES.put("AVAX", new BigDecimal("35.50"));
        BASE_PRICES.put("MATIC", new BigDecimal("0.58"));
    }

    private final ConcurrentHashMap<String, BigDecimal> currentPrices;

    public TickerEngine() {
        this.currentPrices = new ConcurrentHashMap<>(BASE_PRICES);
    }

    @Override
    public Map<String, BigDecimal> getLatestPrices() {
        currentPrices.forEach((symbol, price) -> {
            double fluctuation = ThreadLocalRandom.current().nextDouble(-0.02, 0.02);
            BigDecimal newPrice = price.multiply(BigDecimal.ONE.add(BigDecimal.valueOf(fluctuation)));

            int scale = newPrice.compareTo(BigDecimal.ONE) >= 0 ? 2 : 4;
            newPrice = newPrice.setScale(scale, RoundingMode.HALF_UP);

            if (newPrice.compareTo(BigDecimal.ZERO) <= 0) {
                newPrice = new BigDecimal("0.01");
            }

            currentPrices.put(symbol, newPrice);
        });

        return new HashMap<>(currentPrices);
    }
}
