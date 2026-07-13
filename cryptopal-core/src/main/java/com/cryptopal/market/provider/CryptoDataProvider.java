package com.cryptopal.market.provider;

import java.math.BigDecimal;
import java.util.Map;

public interface CryptoDataProvider {

    Map<String, BigDecimal> getLatestPrices();
}
