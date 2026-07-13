package com.cryptopal.trading.service;

import com.cryptopal.auth.model.User;
import com.cryptopal.auth.repository.UserRepository;
import com.cryptopal.market.service.MarketService;
import com.cryptopal.trading.dto.PortfolioResponse;
import com.cryptopal.trading.dto.TradeRequest;
import com.cryptopal.trading.dto.TradeResponse;
import com.cryptopal.trading.model.Portfolio;
import com.cryptopal.trading.model.Transaction;
import com.cryptopal.trading.repository.PortfolioRepository;
import com.cryptopal.trading.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Core transactional business logic for the Trading and Portfolio module.
 *
 * Every order runs inside a single database transaction: the balance update,
 * the portfolio change, and the ledger insert either all succeed together or
 * all roll back, guaranteeing the ACID integrity required by the spec.
 * Execution prices are always read from the Redis cache (via MarketService)
 * so orders settle at the most recent market tick.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TradeService {

    private final UserRepository userRepository;
    private final PortfolioRepository portfolioRepository;
    private final TransactionRepository transactionRepository;
    private final MarketService marketService;

    /**
     * Executes a buy order: deducts fiat balance, credits the crypto holding,
     * and appends an immutable ledger entry.
     */
    @Transactional
    public TradeResponse buy(Long userId, TradeRequest request) {
        String symbol = request.getSymbol().toUpperCase();
        BigDecimal price = requireCurrentPrice(symbol);

        // Total order cost in fiat, rounded to cents like a real exchange would.
        BigDecimal total = request.getAmount().multiply(price).setScale(2, RoundingMode.HALF_UP);
        if (total.compareTo(new BigDecimal("0.01")) < 0) {
            throw new RuntimeException("Order value is too small. Please increase the amount.");
        }

        // Lock the user row so concurrent orders cannot double-spend the balance.
        User user = userRepository.findWithLockById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getBalance().compareTo(total) < 0) {
            throw new RuntimeException("Insufficient funds to complete this trade");
        }

        // Debit fiat and credit the crypto position.
        user.setBalance(user.getBalance().subtract(total));
        Portfolio portfolio = portfolioRepository.findByUserIdAndSymbol(userId, symbol)
                .orElseGet(() -> Portfolio.builder()
                        .userId(userId)
                        .symbol(symbol)
                        .amount(BigDecimal.ZERO)
                        .build());
        portfolio.setAmount(portfolio.getAmount().add(request.getAmount()));

        userRepository.save(user);
        portfolioRepository.save(portfolio);
        Transaction transaction = logTransaction(userId, symbol, Transaction.Type.BUY, request.getAmount(), price, total);

        log.info("BUY executed: user={} {} {} @ {} (total ${})", userId, request.getAmount(), symbol, price, total);
        return buildResponse("Buy order executed successfully", transaction, user.getBalance(), portfolio.getAmount());
    }

    /**
     * Executes a sell order: deducts the crypto holding, credits the equivalent
     * fiat value back to the balance, and appends an immutable ledger entry.
     */
    @Transactional
    public TradeResponse sell(Long userId, TradeRequest request) {
        String symbol = request.getSymbol().toUpperCase();
        BigDecimal price = requireCurrentPrice(symbol);
        BigDecimal total = request.getAmount().multiply(price).setScale(2, RoundingMode.HALF_UP);

        // Lock both rows involved so concurrent sells cannot overdraw the holding.
        User user = userRepository.findWithLockById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        Portfolio portfolio = portfolioRepository.findByUserIdAndSymbol(userId, symbol)
                .orElseThrow(() -> new RuntimeException("You do not hold any " + symbol));

        if (portfolio.getAmount().compareTo(request.getAmount()) < 0) {
            throw new RuntimeException("Insufficient " + symbol + " balance to complete this trade");
        }

        // Debit the crypto position and credit fiat.
        portfolio.setAmount(portfolio.getAmount().subtract(request.getAmount()));
        user.setBalance(user.getBalance().add(total));

        // Remove fully liquidated positions so the portfolio view stays clean.
        if (portfolio.getAmount().compareTo(BigDecimal.ZERO) == 0) {
            portfolioRepository.delete(portfolio);
        } else {
            portfolioRepository.save(portfolio);
        }
        userRepository.save(user);
        Transaction transaction = logTransaction(userId, symbol, Transaction.Type.SELL, request.getAmount(), price, total);

        log.info("SELL executed: user={} {} {} @ {} (total ${})", userId, request.getAmount(), symbol, price, total);
        return buildResponse("Sell order executed successfully", transaction, user.getBalance(), portfolio.getAmount());
    }

    /** Builds the wallet snapshot shown on the portfolio screen. */
    @Transactional(readOnly = true)
    public PortfolioResponse getPortfolio(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        BigDecimal totalValue = user.getBalance();
        List<PortfolioResponse.Holding> holdings = portfolioRepository.findByUserId(userId).stream()
                .map(p -> {
                    // Value each position at the latest cached market price.
                    BigDecimal currentPrice = marketService.getPriceForSymbol(p.getSymbol());
                    BigDecimal value = currentPrice == null
                            ? null
                            : p.getAmount().multiply(currentPrice).setScale(2, RoundingMode.HALF_UP);
                    return PortfolioResponse.Holding.builder()
                            .symbol(p.getSymbol())
                            .amount(p.getAmount())
                            .currentPrice(currentPrice)
                            .value(value)
                            .build();
                })
                .toList();

        for (PortfolioResponse.Holding holding : holdings) {
            if (holding.getValue() != null) {
                totalValue = totalValue.add(holding.getValue());
            }
        }

        return PortfolioResponse.builder()
                .username(user.getUsername())
                .balance(user.getBalance())
                .holdings(holdings)
                .totalValue(totalValue)
                .build();
    }

    /** Full trade history of the user, newest first. */
    @Transactional(readOnly = true)
    public List<Transaction> getTransactionHistory(Long userId) {
        return transactionRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    /**
     * Fetches the latest price from Redis and fails fast with a readable
     * message if the symbol is unknown or the cache has not been primed yet.
     */
    private BigDecimal requireCurrentPrice(String symbol) {
        BigDecimal price = marketService.getPriceForSymbol(symbol);
        if (price == null) {
            throw new RuntimeException("No market price available for symbol: " + symbol);
        }
        return price;
    }

    /** Appends the immutable ledger row that records this trade. */
    private Transaction logTransaction(Long userId, String symbol, Transaction.Type type,
                                       BigDecimal amount, BigDecimal price, BigDecimal total) {
        return transactionRepository.save(Transaction.builder()
                .userId(userId)
                .symbol(symbol)
                .type(type)
                .amount(amount)
                .price(price)
                .total(total)
                .createdAt(LocalDateTime.now())
                .build());
    }

    private TradeResponse buildResponse(String message, Transaction transaction,
                                        BigDecimal newBalance, BigDecimal newHolding) {
        return TradeResponse.builder()
                .message(message)
                .symbol(transaction.getSymbol())
                .type(transaction.getType().name())
                .amount(transaction.getAmount())
                .price(transaction.getPrice())
                .total(transaction.getTotal())
                .newBalance(newBalance)
                .newHolding(newHolding)
                .build();
    }
}
