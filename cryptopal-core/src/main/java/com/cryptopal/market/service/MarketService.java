package com.cryptopal.market.service;

import com.cryptopal.market.model.PriceHistory;
import com.cryptopal.market.provider.CryptoDataProvider;
import com.cryptopal.market.repository.PriceHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class MarketService {

    private static final String PRICE_PREFIX = "price:";
    private static final List<String> SUPPORTED_SYMBOLS = List.of(
            "BTC", "ETH", "BNB", "SOL", "ADA", "XRP", "DOGE", "DOT", "AVAX", "MATIC"
    );

    private final CryptoDataProvider cryptoDataProvider;
    private final StringRedisTemplate redisTemplate;
    private final PriceHistoryRepository priceHistoryRepository;

    public void updatePrices() {
        Map<String, BigDecimal> prices = cryptoDataProvider.getLatestPrices();
        List<PriceHistory> historyEntries = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        prices.forEach((symbol, price) -> {
            redisTemplate.opsForValue().set(PRICE_PREFIX + symbol, price.toPlainString());

            historyEntries.add(PriceHistory.builder()
                    .symbol(symbol)
                    .price(price)
                    .recordedAt(now)
                    .build());
        });

        priceHistoryRepository.saveAll(historyEntries);
        log.debug("Updated prices for {} symbols", prices.size());
    }

    public Map<String, BigDecimal> getLatestPrices() {
        Map<String, BigDecimal> prices = new LinkedHashMap<>();

        for (String symbol : SUPPORTED_SYMBOLS) {
            String value = redisTemplate.opsForValue().get(PRICE_PREFIX + symbol);
            if (value != null) {
                prices.put(symbol, new BigDecimal(value));
            }
        }

        return prices;
    }

    public BigDecimal getPriceForSymbol(String symbol) {
        String value = redisTemplate.opsForValue().get(PRICE_PREFIX + symbol.toUpperCase());
        if (value == null) {
            return null;
        }
        return new BigDecimal(value);
    }

    public List<PriceHistory> getRecentPriceHistory() {
        LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);
        return priceHistoryRepository.findByRecordedAtAfterOrderByRecordedAtDesc(oneHourAgo);
    }

    /**
     * Historical snapshots for the public history endpoint: the latest entries
     * of a single symbol when one is given, otherwise the last hour of data
     * for all symbols.
     */
    public List<PriceHistory> getPriceHistory(String symbol) {
        if (symbol != null && !symbol.isBlank()) {
            return priceHistoryRepository.findTop10BySymbolOrderByRecordedAtDesc(symbol.toUpperCase());
        }
        return getRecentPriceHistory();
    }
}
