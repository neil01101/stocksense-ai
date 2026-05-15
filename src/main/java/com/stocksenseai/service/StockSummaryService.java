package com.stocksenseai.service;

import com.stocksenseai.dto.HistoricalPriceListResponse;
import com.stocksenseai.dto.NewsSentimentResponse;
import com.stocksenseai.dto.StockAnalysisResponse;
import com.stocksenseai.dto.StockSummaryResponse;
import com.stocksenseai.model.RiskLevel;
import com.stocksenseai.model.SignalType;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class StockSummaryService {

    private static final int DEFAULT_ANALYSIS_DAYS = 100;
    private static final Duration CACHE_DURATION = Duration.ofMinutes(15);
    private static final String DISCLAIMER = "This is educational analysis only and not financial advice.";

    private final StockDataService stockDataService;
    private final StockAnalysisService stockAnalysisService;
    private final NewsSentimentService newsSentimentService;
    private final Map<String, CacheEntry<StockSummaryResponse>> summaryCache = new ConcurrentHashMap<>();

    public StockSummaryService(
            StockDataService stockDataService,
            StockAnalysisService stockAnalysisService,
            NewsSentimentService newsSentimentService
    ) {
        this.stockDataService = stockDataService;
        this.stockAnalysisService = stockAnalysisService;
        this.newsSentimentService = newsSentimentService;
    }

    public StockSummaryResponse getStockSummary(String symbol) {
        String cleanSymbol = validateSymbol(symbol);
        StockSummaryResponse cachedSummary = getCachedValue(cleanSymbol);
        if (cachedSummary != null) {
            return cachedSummary;
        }

        HistoricalPriceListResponse historicalPrices = stockDataService.getHistoricalPrices(cleanSymbol, DEFAULT_ANALYSIS_DAYS);
        StockAnalysisResponse analysis = stockAnalysisService.analyze(historicalPrices);
        NewsSentimentResponse newsSentiment = getNewsSentimentSafely(cleanSymbol);
        StockSummaryResponse summary = buildSummary(analysis, newsSentiment);

        summaryCache.put(cleanSymbol, new CacheEntry<>(summary, Instant.now()));
        return summary;
    }

    private String validateSymbol(String symbol) {
        if (symbol == null || symbol.trim().isEmpty()) {
            return "";
        }
        return symbol.trim().toUpperCase();
    }

    private NewsSentimentResponse getNewsSentimentSafely(String symbol) {
        try {
            return newsSentimentService.getNewsSentiment(symbol);
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private StockSummaryResponse buildSummary(StockAnalysisResponse analysis, NewsSentimentResponse newsSentiment) {
        String sentiment = newsSentiment == null ? "UNAVAILABLE" : newsSentiment.getOverallSentiment();
        List<String> keyStrengths = buildKeyStrengths(analysis, sentiment);
        List<String> keyRisks = buildKeyRisks(analysis, sentiment);

        return new StockSummaryResponse(
                analysis.getSymbol(),
                buildSummaryTitle(analysis),
                buildOverallSummary(analysis),
                buildTechnicalSummary(analysis),
                buildRiskSummary(analysis),
                buildNewsSummary(analysis.getSymbol(), newsSentiment),
                buildActionSummary(analysis),
                keyStrengths,
                keyRisks,
                analysis.getSignal(),
                analysis.getRiskLevel(),
                analysis.getTrendDirection(),
                sentiment,
                DISCLAIMER,
                "stocksense-rules"
        );
    }

    private String buildSummaryTitle(StockAnalysisResponse analysis) {
        if (analysis.getSignal() == SignalType.BUY) {
            return analysis.getSymbol() + " shows positive technical momentum";
        }
        if (analysis.getSignal() == SignalType.SELL) {
            return analysis.getSymbol() + " shows weaker technical conditions";
        }
        if (analysis.getSignal() == SignalType.WARNING) {
            return analysis.getSymbol() + " shows momentum but elevated risk";
        }
        return analysis.getSymbol() + " shows mixed or neutral conditions";
    }

    private String buildOverallSummary(StockAnalysisResponse analysis) {
        String signalText = analysis.getSignal() == null ? "HOLD" : analysis.getSignal().name();
        return analysis.getSymbol() + " is currently showing a " + lower(analysis.getTrendDirection())
                + " technical trend with a " + signalText + " signal and "
                + lowerRisk(analysis.getRiskLevel()) + " risk. " + analysis.getSignalExplanation();
    }

    private String buildTechnicalSummary(StockAnalysisResponse analysis) {
        boolean above20 = isGreaterThan(analysis.getCurrentPrice(), analysis.getMovingAverage20());
        boolean above50 = isGreaterThan(analysis.getCurrentPrice(), analysis.getMovingAverage50());

        if (above20 && above50) {
            return "The stock is trading above its 20-day and 50-day moving averages, which can indicate positive price momentum.";
        }
        if (!above20 && !above50) {
            return "The stock is trading below its 20-day and 50-day moving averages, which can indicate weaker technical momentum.";
        }
        return "The stock has mixed moving-average signals, so the technical picture is not strongly one-sided.";
    }

    private String buildRiskSummary(StockAnalysisResponse analysis) {
        if (analysis.getRiskLevel() == RiskLevel.HIGH) {
            return "Risk is marked HIGH because one or more technical risk factors are elevated, such as RSI, volatility, or trend weakness.";
        }
        if (analysis.getRiskLevel() == RiskLevel.LOW) {
            return "Risk is marked LOW because current technical conditions appear relatively stable based on the app's rules.";
        }
        return "Risk is marked MEDIUM because the stock has a mix of stable and cautionary technical conditions.";
    }

    private String buildNewsSummary(String symbol, NewsSentimentResponse newsSentiment) {
        if (newsSentiment == null) {
            return "News sentiment data is currently unavailable.";
        }
        if ("POSITIVE".equals(newsSentiment.getOverallSentiment())) {
            return "Recent news sentiment for " + symbol + " appears mostly positive, which may support market optimism but should not be used alone.";
        }
        if ("NEGATIVE".equals(newsSentiment.getOverallSentiment())) {
            return "Recent news sentiment for " + symbol + " appears mostly negative, which may be a caution factor.";
        }
        if ("MIXED".equals(newsSentiment.getOverallSentiment())) {
            return "Recent news sentiment for " + symbol + " is mixed, so news does not point clearly in one direction.";
        }
        return "Recent news sentiment for " + symbol + " appears mostly neutral.";
    }

    private String buildActionSummary(StockAnalysisResponse analysis) {
        if (analysis.getSignal() == SignalType.BUY) {
            return "This stock may be worth watching as a positive technical setup, but risk controls and further research are still important.";
        }
        if (analysis.getSignal() == SignalType.SELL) {
            return "This stock shows weaker technical conditions, so caution may be appropriate before considering new exposure.";
        }
        if (analysis.getSignal() == SignalType.WARNING) {
            return "This stock may be worth watching, but the current technical risk suggests caution rather than aggressive buying.";
        }
        return "This stock has mixed signals, so waiting for clearer confirmation may be reasonable.";
    }

    private List<String> buildKeyStrengths(StockAnalysisResponse analysis, String sentiment) {
        List<String> strengths = new ArrayList<>();
        if (isGreaterThan(analysis.getCurrentPrice(), analysis.getMovingAverage50())) {
            strengths.add("Price is above the 50-day moving average");
        }
        if ("UPWARD".equals(analysis.getTrendDirection())) {
            strengths.add("Trend direction is upward");
        }
        if (isGreaterThan(analysis.getForecastPrice(), analysis.getCurrentPrice())) {
            strengths.add("Forecast price is above current price");
        }
        if ("POSITIVE".equals(sentiment)) {
            strengths.add("News sentiment is positive");
        }
        if (analysis.getSignal() == SignalType.BUY) {
            strengths.add("Signal is BUY based on the app's technical rules");
        }
        if (strengths.isEmpty()) {
            strengths.add("No strong technical strengths were detected yet");
        }
        return strengths;
    }

    private List<String> buildKeyRisks(StockAnalysisResponse analysis, String sentiment) {
        List<String> risks = new ArrayList<>();
        if (analysis.getRsi() != null && analysis.getRsi().compareTo(BigDecimal.valueOf(70)) > 0) {
            risks.add("RSI is above 70 and may indicate overbought conditions");
        }
        if (analysis.getRiskLevel() == RiskLevel.HIGH) {
            risks.add("Risk level is high");
        }
        if (analysis.getVolatilityPercent() != null
                && analysis.getVolatilityPercent().compareTo(BigDecimal.valueOf(5)) > 0) {
            risks.add("Volatility is elevated");
        }
        if (analysis.getSignal() == SignalType.WARNING) {
            risks.add("Signal is WARNING");
        }
        if (analysis.getSignal() == SignalType.SELL) {
            risks.add("Signal is SELL");
        }
        if ("NEGATIVE".equals(sentiment)) {
            risks.add("News sentiment is negative");
        }
        if (risks.isEmpty()) {
            risks.add("No major risk flags were detected by the current rules");
        }
        return risks;
    }

    private boolean isGreaterThan(BigDecimal left, BigDecimal right) {
        return left != null && right != null && left.compareTo(right) > 0;
    }

    private String lower(String value) {
        return value == null ? "unknown" : value.toLowerCase();
    }

    private String lowerRisk(RiskLevel riskLevel) {
        return riskLevel == null ? "unknown" : riskLevel.name().toLowerCase();
    }

    private StockSummaryResponse getCachedValue(String symbol) {
        CacheEntry<StockSummaryResponse> entry = summaryCache.get(symbol);
        if (entry == null) {
            return null;
        }

        if (Duration.between(entry.createdAt(), Instant.now()).compareTo(CACHE_DURATION) > 0) {
            summaryCache.remove(symbol);
            return null;
        }

        return entry.value();
    }

    private record CacheEntry<T>(T value, Instant createdAt) {
    }
}
