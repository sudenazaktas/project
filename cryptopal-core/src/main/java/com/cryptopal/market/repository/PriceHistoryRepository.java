package com.cryptopal.market.repository;

import com.cryptopal.market.model.PriceHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PriceHistoryRepository extends JpaRepository<PriceHistory, Long> {

    List<PriceHistory> findTop10BySymbolOrderByRecordedAtDesc(String symbol);

    List<PriceHistory> findByRecordedAtAfterOrderByRecordedAtDesc(LocalDateTime since);
}
