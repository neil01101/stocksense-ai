package com.stocksenseai.service;

import com.stocksenseai.dto.HistoricalPriceListResponse;
import com.stocksenseai.dto.HistoricalPriceResponse;
import com.stocksenseai.dto.MarketPhaseResponse;
import com.stocksenseai.dto.StockAnalysisResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class MarketPhaseService {

    private static final int HISTORY_DAYS = 250;
    private static final Duration CACHE_DURATION = Duration.ofMinutes(15);
    private static final String DISCLAIMER = "This is educational analysis only and not financial advice.";

    private final StockDataService stockDataService;
    private final StockAnalysisService stockAnalysisService;
    private final Map<String, CacheEntry<MarketPhaseResponse>> marketPhaseCache = new ConcurrentHashMap<>();

    public MarketPhaseService(StockDataService stockDataService, StockAnalysisService stockAnalysisService) {
        this.stockDataService = stockDataService;
        this.stockAnalysisService = stockAnalysisService;
    }

    public MarketPhaseResponse getMarketPhase(String symbol) {
        String cleanSymbol = symbol == null ? "" : symbol.trim().toUpperCase();
        MarketPhaseResponse cachedResponse = getCachedValue(cleanSymbol);
        if (cachedResponse != null) {
            return cachedResponse;
        }

        HistoricalPriceListResponse history = stockDataService.getHistoricalPrices(cleanSymbol, HISTORY_DAYS);
        StockAnalysisResponse analysis = stockAnalysisService.analyze(history);
        MarketPhaseResponse response = calculateMarketPhase(history, analysis);

        marketPhaseCache.put(cleanSymbol, new CacheEntry<>(response, Instant.now()));
        return response;
    }

    private MarketPhaseResponse calculateMarketPhase(
            HistoricalPriceListResponse history,
            StockAnalysisResponse analysis
    ) {
        List<HistoricalPriceResponse> prices = new ArrayList<>(history.getPrices());
        prices.sort(Comparator.comparing(HistoricalPriceResponse::getDate));
        List<BigDecimal> closes = prices.stream()
                .map(HistoricalPriceResponse::getClosePrice)
                .toList();

        BigDecimal currentPrice = analysis.getCurrentPrice();
        BigDecimal ma20 = analysis.getMovingAverage20();
        BigDecimal ma50 = analysis.getMovingAverage50();
        BigDecimal ma200 = movingAverage(closes, 200);
        BigDecimal recentChangePercent = recentChangePercent(closes, 20);
        BigDecimal recentAverage = averageWindow(closes, 10, 0);
        BigDecimal olderAverage = averageWindow(closes, 10, 10);
        boolean recovery = recentAverage != null && olderAverage != null && recentAverage.compareTo(olderAverage) > 0;
        int bullishScore = bullishScore(analysis, ma20, ma50, ma200, recentChangePercent, recovery);
        int bearishScore = bearishScore(analysis, ma20, ma50, ma200, recentChangePercent, recovery);
        String marketPhase = determinePhase(analysis, ma20, ma50, ma200, recentChangePercent, recovery, bullishScore, bearishScore);
        int phaseScore = Math.max(0, Math.min(100, 50 + bullishScore - bearishScore));
        List<String> bullishFactors = buildBullishFactors(analysis, ma20, ma50, ma200, recovery);
        List<String> bearishFactors = buildBearishFactors(analysis, ma20, ma50, ma200, recentChangePercent);

        return new MarketPhaseResponse(
                history.getSymbol(),
                marketPhase,
                labelFor(marketPhase),
                phaseScore,
                bullishScore,
                bearishScore,
                currentPrice,
                ma20,
                ma50,
                ma200,
                analysis.getRsi(),
                analysis.getVolatilityPercent(),
                analysis.getTrendDirection(),
                analysis.getForecastPrice(),
                explanationFor(marketPhase),
                bullishFactors,
                bearishFactors,
                DISCLAIMER,
                history.getProvider()
        );
    }

    private String determinePhase(
            StockAnalysisResponse analysis,
            BigDecimal ma20,
            BigDecimal ma50,
            BigDecimal ma200,
            BigDecimal recentChangePercent,
            boolean recovery,
            int bullishScore,
            int bearishScore
    ) {
        if (greaterThan(analysis.getVolatilityPercent(), BigDecimal.valueOf(5))) {
            return "HIGH_VOLATILITY";
        }

        boolean above20 = greaterThan(analysis.getCurrentPrice(), ma20);
        boolean above50 = greaterThan(analysis.getCurrentPrice(), ma50);
        boolean above200 = ma200 == null || greaterThan(analysis.getCurrentPrice(), ma200);
        boolean ma20Above50 = greaterThan(ma20, ma50);
        boolean forecastUp = greaterThan(analysis.getForecastPrice(), analysis.getCurrentPrice());
        boolean rsiNotExtreme = analysis.getRsi() == null || analysis.getRsi().compareTo(BigDecimal.valueOf(75)) < 0;
        boolean below20 = lessThan(analysis.getCurrentPrice(), ma20);
        boolean below50 = lessThan(analysis.getCurrentPrice(), ma50);
        boolean ma20Below50 = lessThan(ma20, ma50);
        boolean forecastDown = lessThan(analysis.getForecastPrice(), analysis.getCurrentPrice());

        if (above20 && above50 && above200 && ma20Above50 && "UPWARD".equals(analysis.getTrendDirection()) && forecastUp && rsiNotExtreme) {
            return "BULL_RUN";
        }
        if (below20 && below50 && ma20Below50 && "DOWNWARD".equals(analysis.getTrendDirection()) && forecastDown) {
            return "BEAR_RUN";
        }
        if (below20 && (above50 || above200) && bullishScore >= bearishScore) {
            return "CORRECTION";
        }
        if (recovery && bullishScore > bearishScore && !"DOWNWARD".equals(analysis.getTrendDirection())) {
            return "RECOVERY";
        }
        if (above20 && above50 && between(analysis.getRsi(), 40, 70)) {
            return "EARLY_BULLISH";
        }
        if (below20 && (lessThan(recentChangePercent, BigDecimal.ZERO) || bearishScore > bullishScore)) {
            return "EARLY_BEARISH";
        }
        if ("SIDEWAYS".equals(analysis.getTrendDirection()) || Math.abs(bullishScore - bearishScore) <= 10) {
            return "SIDEWAYS";
        }

        return bullishScore > bearishScore ? "EARLY_BULLISH" : "EARLY_BEARISH";
    }

    private int bullishScore(
            StockAnalysisResponse analysis,
            BigDecimal ma20,
            BigDecimal ma50,
            BigDecimal ma200,
            BigDecimal recentChangePercent,
            boolean recovery
    ) {
        int score = 0;
        if (greaterThan(analysis.getCurrentPrice(), ma20)) score += 18;
        if (greaterThan(analysis.getCurrentPrice(), ma50)) score += 18;
        if (ma200 == null || greaterThan(analysis.getCurrentPrice(), ma200)) score += 12;
        if (greaterThan(ma20, ma50)) score += 14;
        if ("UPWARD".equals(analysis.getTrendDirection())) score += 14;
        if (greaterThan(analysis.getForecastPrice(), analysis.getCurrentPrice())) score += 10;
        if (between(analysis.getRsi(), 40, 70)) score += 8;
        if (greaterThan(recentChangePercent, BigDecimal.ZERO)) score += 6;
        if (recovery) score += 8;
        return Math.min(100, score);
    }

    private int bearishScore(
            StockAnalysisResponse analysis,
            BigDecimal ma20,
            BigDecimal ma50,
            BigDecimal ma200,
            BigDecimal recentChangePercent,
            boolean recovery
    ) {
        int score = 0;
        if (lessThan(analysis.getCurrentPrice(), ma20)) score += 18;
        if (lessThan(analysis.getCurrentPrice(), ma50)) score += 18;
        if (ma200 != null && lessThan(analysis.getCurrentPrice(), ma200)) score += 12;
        if (lessThan(ma20, ma50)) score += 14;
        if ("DOWNWARD".equals(analysis.getTrendDirection())) score += 14;
        if (lessThan(analysis.getForecastPrice(), analysis.getCurrentPrice())) score += 10;
        if (analysis.getRsi() != null && analysis.getRsi().compareTo(BigDecimal.valueOf(70)) > 0) score += 8;
        if (lessThan(recentChangePercent, BigDecimal.ZERO)) score += 6;
        if (!recovery) score += 4;
        return Math.min(100, score);
    }

    private List<String> buildBullishFactors(StockAnalysisResponse analysis, BigDecimal ma20, BigDecimal ma50, BigDecimal ma200, boolean recovery) {
        List<String> factors = new ArrayList<>();
        if (greaterThan(analysis.getCurrentPrice(), ma20)) factors.add("Price is above the 20-day moving average");
        if (greaterThan(analysis.getCurrentPrice(), ma50)) factors.add("Price is above the 50-day moving average");
        if (ma200 == null || greaterThan(analysis.getCurrentPrice(), ma200)) factors.add("Price is above or near the 200-day moving average");
        if (greaterThan(ma20, ma50)) factors.add("20-day moving average is above the 50-day moving average");
        if ("UPWARD".equals(analysis.getTrendDirection())) factors.add("Trend direction is upward");
        if (greaterThan(analysis.getForecastPrice(), analysis.getCurrentPrice())) factors.add("Forecast price is above current price");
        if (recovery) factors.add("Recent average is improving compared with the older average");
        if (factors.isEmpty()) factors.add("No strong bullish factors were detected");
        return factors;
    }

    private List<String> buildBearishFactors(StockAnalysisResponse analysis, BigDecimal ma20, BigDecimal ma50, BigDecimal ma200, BigDecimal recentChangePercent) {
        List<String> factors = new ArrayList<>();
        if (lessThan(analysis.getCurrentPrice(), ma20)) factors.add("Price is below the 20-day moving average");
        if (lessThan(analysis.getCurrentPrice(), ma50)) factors.add("Price is below the 50-day moving average");
        if (ma200 != null && lessThan(analysis.getCurrentPrice(), ma200)) factors.add("Price is below the 200-day moving average");
        if (lessThan(ma20, ma50)) factors.add("20-day moving average is below the 50-day moving average");
        if ("DOWNWARD".equals(analysis.getTrendDirection())) factors.add("Trend direction is downward");
        if (lessThan(analysis.getForecastPrice(), analysis.getCurrentPrice())) factors.add("Forecast price is below current price");
        if (lessThan(recentChangePercent, BigDecimal.ZERO)) factors.add("Recent 20-day price change is negative");
        if (factors.isEmpty()) factors.add("No major bearish factors were detected");
        return factors;
    }

    private String explanationFor(String marketPhase) {
        return switch (marketPhase) {
            case "BULL_RUN" -> "The stock appears to be in a bull run because price is above key moving averages, the short-term average is above the medium-term average, and trend direction is upward.";
            case "EARLY_BULLISH" -> "The stock appears to be entering an early bullish phase because price and momentum are improving, but the setup is not yet a full bull run.";
            case "BEAR_RUN" -> "The stock appears to be in a bear run because price is below key moving averages and the trend direction is downward.";
            case "EARLY_BEARISH" -> "The stock appears to be entering an early bearish phase because price has weakened relative to recent averages.";
            case "CORRECTION" -> "The stock may be in a correction because it has pulled back from recent strength but has not fully entered a bearish phase.";
            case "RECOVERY" -> "The stock may be in a recovery phase because recent prices are improving after a weaker period.";
            case "HIGH_VOLATILITY" -> "The stock is showing high volatility, which can make signals less stable and increases short-term uncertainty.";
            default -> "The stock appears to be moving sideways because price movement and trend signals are not strongly bullish or bearish.";
        };
    }

    private String labelFor(String marketPhase) {
        return marketPhase.replace("_", " ");
    }

    private BigDecimal movingAverage(List<BigDecimal> closes, int days) {
        if (closes.size() < days) {
            return null;
        }
        BigDecimal total = closes.subList(closes.size() - days, closes.size())
                .stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return total.divide(BigDecimal.valueOf(days), 4, RoundingMode.HALF_UP);
    }

    private BigDecimal averageWindow(List<BigDecimal> closes, int days, int offsetFromEnd) {
        if (closes.size() < days + offsetFromEnd) {
            return null;
        }
        int end = closes.size() - offsetFromEnd;
        int start = end - days;
        BigDecimal total = closes.subList(start, end).stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return total.divide(BigDecimal.valueOf(days), 8, RoundingMode.HALF_UP);
    }

    private BigDecimal recentChangePercent(List<BigDecimal> closes, int days) {
        if (closes.size() <= days) {
            return BigDecimal.ZERO;
        }
        BigDecimal previous = closes.get(closes.size() - days - 1);
        BigDecimal current = closes.get(closes.size() - 1);
        if (previous.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return current.subtract(previous).divide(previous, 8, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));
    }

    private boolean greaterThan(BigDecimal left, BigDecimal right) {
        return left != null && right != null && left.compareTo(right) > 0;
    }

    private boolean lessThan(BigDecimal left, BigDecimal right) {
        return left != null && right != null && left.compareTo(right) < 0;
    }

    private boolean between(BigDecimal value, int low, int high) {
        return value != null
                && value.compareTo(BigDecimal.valueOf(low)) >= 0
                && value.compareTo(BigDecimal.valueOf(high)) <= 0;
    }

    private MarketPhaseResponse getCachedValue(String symbol) {
        CacheEntry<MarketPhaseResponse> entry = marketPhaseCache.get(symbol);
        if (entry == null) {
            return null;
        }
        if (Duration.between(entry.createdAt(), Instant.now()).compareTo(CACHE_DURATION) > 0) {
            marketPhaseCache.remove(symbol);
            return null;
        }
        return entry.value();
    }

    private record CacheEntry<T>(T value, Instant createdAt) {
    }
}
