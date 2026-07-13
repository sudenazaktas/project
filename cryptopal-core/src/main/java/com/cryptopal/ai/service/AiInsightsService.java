package com.cryptopal.ai.service;

import com.cryptopal.ai.client.GeminiClient;
import com.cryptopal.ai.dto.ChatResponse;
import com.cryptopal.auth.model.User;
import com.cryptopal.auth.repository.UserRepository;
import com.cryptopal.market.model.PriceHistory;
import com.cryptopal.market.service.MarketService;
import com.cryptopal.trading.model.Portfolio;
import com.cryptopal.trading.model.Transaction;
import com.cryptopal.trading.repository.PortfolioRepository;
import com.cryptopal.trading.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * AI Insights module: gathers the user's live context on demand and turns a
 * free-form chat question into a structured Gemini prompt.
 *
 * Context sources, as required by the spec:
 *  - account details and holdings from PostgreSQL,
 *  - recent transaction ledger from PostgreSQL,
 *  - price trend snapshots from PostgreSQL,
 *  - the absolute latest market prices from the Redis cache.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiInsightsService {

    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final GeminiClient geminiClient;
    private final UserRepository userRepository;
    private final PortfolioRepository portfolioRepository;
    private final TransactionRepository transactionRepository;
    private final MarketService marketService;

    /**
     * Answers a user question. Any failure while talking to the LLM (missing
     * key, timeout, rate limit, network error) is caught here and converted
     * into a clean fallback payload so the request never hangs or crashes.
     */
    public ChatResponse chat(Long userId, String message) {
        String prompt = buildPrompt(userId, message);

        try {
            String reply = geminiClient.generateContent(prompt);
            return ChatResponse.builder()
                    .reply(reply)
                    .success(true)
                    .timestamp(LocalDateTime.now())
                    .build();
        } catch (Exception e) {
            // Resilient fallback: log the technical cause, return a readable message.
            log.error("LLM call failed: {}", e.getMessage());
            return ChatResponse.builder()
                    .reply("The AI assistant is temporarily unavailable. Please try again in a moment.")
                    .success(false)
                    .timestamp(LocalDateTime.now())
                    .build();
        }
    }

    /**
     * Assembles the structured prompt: role instructions, then the enriched
     * data context, then the user's actual question.
     */
    private String buildPrompt(Long userId, String message) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        StringBuilder prompt = new StringBuilder();

        prompt.append("""
                You are CryptoPal, the built-in AI assistant of a cryptocurrency trading platform.
                Answer the user's question using ONLY the context below. Stay strictly on topics of:
                their account information, their portfolio, their recent transactions, recent market
                trends, and general insights about the listed cryptocurrencies. Politely refuse
                anything else. Never present guesses as guaranteed financial outcomes.
                Respond in clean Markdown, keep it concise and friendly.

                """);

        prompt.append("## User Account\n")
                .append("- Username: ").append(user.getUsername()).append("\n")
                .append("- Cash balance: $").append(user.getBalance()).append("\n\n");

        appendPortfolio(prompt, userId);
        appendLatestPrices(prompt);
        appendPriceTrends(prompt);
        appendRecentTransactions(prompt, userId);

        prompt.append("## User Question\n").append(message).append("\n");

        return prompt.toString();
    }

    /** Adds current holdings valued at the latest cached prices. */
    private void appendPortfolio(StringBuilder prompt, Long userId) {
        List<Portfolio> holdings = portfolioRepository.findByUserId(userId);
        prompt.append("## Portfolio Holdings\n");
        if (holdings.isEmpty()) {
            prompt.append("- (no crypto holdings yet)\n");
        } else {
            for (Portfolio holding : holdings) {
                BigDecimal price = marketService.getPriceForSymbol(holding.getSymbol());
                prompt.append("- ").append(holding.getSymbol())
                        .append(": ").append(holding.getAmount().stripTrailingZeros().toPlainString());
                if (price != null) {
                    BigDecimal value = holding.getAmount().multiply(price).setScale(2, RoundingMode.HALF_UP);
                    prompt.append(" (~$").append(value).append(" at current price)");
                }
                prompt.append("\n");
            }
        }
        prompt.append("\n");
    }

    /** Adds the real-time prices pulled from Redis. */
    private void appendLatestPrices(StringBuilder prompt) {
        Map<String, BigDecimal> prices = marketService.getLatestPrices();
        prompt.append("## Latest Market Prices (real-time)\n");
        prices.forEach((symbol, price) ->
                prompt.append("- ").append(symbol).append(": $").append(price).append("\n"));
        prompt.append("\n");
    }

    /**
     * Summarizes the last hour of persisted snapshots into one line per symbol
     * (oldest price -> newest price and percentage change) so the prompt stays
     * compact instead of dumping raw history rows.
     */
    private void appendPriceTrends(StringBuilder prompt) {
        List<PriceHistory> history = marketService.getRecentPriceHistory();
        prompt.append("## Price Trend (last hour)\n");
        if (history.isEmpty()) {
            prompt.append("- (no historical data recorded yet)\n\n");
            return;
        }

        Map<String, List<PriceHistory>> bySymbol = history.stream()
                .collect(Collectors.groupingBy(PriceHistory::getSymbol, TreeMap::new, Collectors.toList()));

        bySymbol.forEach((symbol, entries) -> {
            // Entries arrive newest-first; find the two ends of the window.
            PriceHistory newest = entries.stream()
                    .max(Comparator.comparing(PriceHistory::getRecordedAt)).orElseThrow();
            PriceHistory oldest = entries.stream()
                    .min(Comparator.comparing(PriceHistory::getRecordedAt)).orElseThrow();

            prompt.append("- ").append(symbol)
                    .append(": $").append(oldest.getPrice())
                    .append(" -> $").append(newest.getPrice());

            if (oldest.getPrice().compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal changePct = newest.getPrice().subtract(oldest.getPrice())
                        .divide(oldest.getPrice(), 6, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100))
                        .setScale(2, RoundingMode.HALF_UP);
                prompt.append(" (").append(changePct.signum() >= 0 ? "+" : "").append(changePct).append("%)");
            }
            prompt.append("\n");
        });
        prompt.append("\n");
    }

    /** Adds the user's ten most recent trades from the immutable ledger. */
    private void appendRecentTransactions(StringBuilder prompt, Long userId) {
        List<Transaction> transactions = transactionRepository.findTop10ByUserIdOrderByCreatedAtDesc(userId);
        prompt.append("## Recent Transactions (newest first)\n");
        if (transactions.isEmpty()) {
            prompt.append("- (no transactions yet)\n");
        } else {
            for (Transaction tx : transactions) {
                prompt.append("- ").append(tx.getCreatedAt().format(TS_FORMAT))
                        .append(" | ").append(tx.getType())
                        .append(" ").append(tx.getAmount().stripTrailingZeros().toPlainString())
                        .append(" ").append(tx.getSymbol())
                        .append(" @ $").append(tx.getPrice())
                        .append(" (total $").append(tx.getTotal()).append(")\n");
            }
        }
        prompt.append("\n");
    }
}
