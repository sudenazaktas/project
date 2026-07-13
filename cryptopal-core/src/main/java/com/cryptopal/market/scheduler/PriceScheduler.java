package com.cryptopal.market.scheduler;

import com.cryptopal.market.service.MarketService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PriceScheduler {

    private final MarketService marketService;

    @PostConstruct
    public void init() {
        log.info("Initializing price data...");
        marketService.updatePrices();
        log.info("Initial price data loaded successfully");
    }

    @Scheduled(fixedRate = 15000)
    public void schedulePriceUpdate() {
        log.debug("Scheduled price update triggered");
        marketService.updatePrices();
    }
}
