package com.stocksenseai.service;

import com.stocksenseai.dto.HistoricalPriceListResponse;
import com.stocksenseai.dto.SectorComparisonListResponse;
import com.stocksenseai.dto.SectorComparisonResponse;
import com.stocksenseai.dto.SectorStockResponse;
import com.stocksenseai.dto.StockAnalysisResponse;
import com.stocksenseai.model.RiskLevel;
import com.stocksenseai.model.SignalType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class SectorComparisonService {

    private static final int DEFAULT_ANALYSIS_DAYS = 100;
    private static final String DISCLAIMER = "This is educational analysis only and not financial advice.";
    private static final Map<String, List<String>> SECTOR_SYMBOLS = new LinkedHashMap<>();

    static {
        SECTOR_SYMBOLS.put("Technology", List.of("AAPL", "MSFT", "NVDA", "AMD", "META", "GOOGL"));
        SECTOR_SYMBOLS.put("Consumer", List.of("AMZN", "NFLX", "TSLA", "MCD", "NKE"));
        SECTOR_SYMBOLS.put("Finance", List.of("JPM", "BAC", "GS", "MS", "V"));
        SECTOR_SYMBOLS.put("Healthcare", List.of("JNJ", "PFE", "UNH", "ABBV", "MRK"));
        SECTOR_SYMBOLS.put("Energy", List.of("XOM", "CVX", "COP", "SLB"));
    }

    private final StockDataService stockDataService;
    private final StockAnalysisService stockAnalysisService;
    private final RecommendationScoreService recommendationScoreService;

    public SectorComparisonService(
            StockDataService stockDataService,
            StockAnalysisService stockAnalysisService,
            RecommendationScoreService recommendationScoreService
    ) {
        this.stockDataService = stockDataService;
        this.stockAnalysisService = stockAnalysisService;
        this.recommendationScoreService = recommendationScoreService;
    }

    public SectorComparisonListResponse compareSectors(String sector) {
        List<SectorComparisonResponse> sectors = SECTOR_SYMBOLS.entrySet()
                .stream()
                .filter(entry -> sector == null
                        || sector.trim().isEmpty()
                        || entry.getKey().equalsIgnoreCase(sector.trim()))
                .map(entry -> analyzeSector(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(this::scoreForSorting).reversed())
                .toList();

        for (int index = 0; index < sectors.size(); index++) {
            sectors.get(index).setRank(index + 1);
        }

        return new SectorComparisonListResponse(sectors, DISCLAIMER);
    }

    private SectorComparisonResponse analyzeSector(String sectorName, List<String> symbols) {
        List<SectorStockResponse> stocks = symbols.stream()
                .map(this::analyzeStockSafely)
                .sorted(Comparator.comparing(this::stockScoreForSorting).reversed())
                .toList();
        List<SectorStockResponse> successfulStocks = stocks.stream()
                .filter(stock -> stock.getError() == null)
                .toList();
        int totalStockCount = stocks.size();
        int successfulStockCount = successfulStocks.size();
        int failedStockCount = totalStockCount - successfulStockCount;
        boolean partialData = failedStockCount > 0;
        String sectorErrorMessage = buildSectorErrorMessage(successfulStockCount, failedStockCount);

        if (successfulStocks.isEmpty()) {
            return new SectorComparisonResponse(
                    null,
                    sectorName,
                    null,
                    null,
                    null,
                    null,
                    0,
                    0,
                    0,
                    0,
                    0,
                    "N/A",
                    "N/A",
                    "UNAVAILABLE",
                    "UNKNOWN",
                    "This sector could not be analyzed because stock data was unavailable.",
                    successfulStockCount,
                    failedStockCount,
                    totalStockCount,
                    partialData,
                    sectorErrorMessage,
                    stocks
            );
        }

        BigDecimal averageScore = averageScores(successfulStocks);
        BigDecimal averageRsi = averageDecimals(successfulStocks.stream().map(SectorStockResponse::getRsi).toList());
        BigDecimal averageVolatility = averageDecimals(successfulStocks.stream().map(SectorStockResponse::getVolatilityPercent).toList());
        BigDecimal averageForecastUpside = averageForecastUpside(successfulStocks);
        int buyCount = countSignals(successfulStocks, SignalType.BUY);
        int holdCount = countSignals(successfulStocks, SignalType.HOLD);
        int sellCount = countSignals(successfulStocks, SignalType.SELL);
        int warningCount = countSignals(successfulStocks, SignalType.WARNING);
        int highRiskCount = (int) successfulStocks.stream()
                .filter(stock -> stock.getRiskLevel() == RiskLevel.HIGH)
                .count();
        String topStock = successfulStocks.stream()
                .max(Comparator.comparing(SectorStockResponse::getScore))
                .map(SectorStockResponse::getSymbol)
                .orElse(null);
        String weakestStock = successfulStocks.stream()
                .min(Comparator.comparing(SectorStockResponse::getScore))
                .map(SectorStockResponse::getSymbol)
                .orElse(null);
        RiskLevel sectorRiskLevel = determineSectorRisk(averageVolatility, highRiskCount, warningCount);
        String sectorRiskLevelText = sectorRiskLevel.name();
        String sectorSignal = determineSectorSignal(averageScore, buyCount, sellCount, warningCount, sectorRiskLevelText);

        return new SectorComparisonResponse(
                null,
                sectorName,
                averageScore,
                averageRsi,
                averageVolatility,
                averageForecastUpside,
                buyCount,
                holdCount,
                sellCount,
                warningCount,
                highRiskCount,
                topStock,
                weakestStock,
                sectorSignal,
                sectorRiskLevelText,
                buildSectorSummary(sectorName, sectorSignal, averageScore, topStock, weakestStock, partialData),
                successfulStockCount,
                failedStockCount,
                totalStockCount,
                partialData,
                sectorErrorMessage,
                stocks
        );
    }

    private SectorStockResponse analyzeStockSafely(String symbol) {
        try {
            HistoricalPriceListResponse history = stockDataService.getHistoricalPrices(symbol, DEFAULT_ANALYSIS_DAYS);
            StockAnalysisResponse analysis = stockAnalysisService.analyze(history);
            int score = recommendationScoreService.calculateScore(analysis);

            return SectorStockResponse.fromAnalysis(analysis, score);
        } catch (RuntimeException exception) {
            return SectorStockResponse.failed(symbol, exception.getMessage());
        }
    }

    private BigDecimal averageScores(List<SectorStockResponse> stocks) {
        if (stocks.isEmpty()) {
            return null;
        }

        BigDecimal total = stocks.stream()
                .map(stock -> BigDecimal.valueOf(stock.getScore()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return total.divide(BigDecimal.valueOf(stocks.size()), 4, RoundingMode.HALF_UP);
    }

    private BigDecimal averageDecimals(List<BigDecimal> values) {
        List<BigDecimal> cleanValues = values.stream()
                .filter(value -> value != null)
                .toList();

        if (cleanValues.isEmpty()) {
            return null;
        }

        BigDecimal total = cleanValues.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return total.divide(BigDecimal.valueOf(cleanValues.size()), 4, RoundingMode.HALF_UP);
    }

    private BigDecimal averageForecastUpside(List<SectorStockResponse> stocks) {
        List<BigDecimal> upsideValues = stocks.stream()
                .filter(stock -> stock.getCurrentPrice() != null
                        && stock.getForecastPrice() != null
                        && stock.getCurrentPrice().compareTo(BigDecimal.ZERO) > 0)
                .map(stock -> stock.getForecastPrice()
                        .subtract(stock.getCurrentPrice())
                        .divide(stock.getCurrentPrice(), 8, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100)))
                .toList();

        return averageDecimals(upsideValues);
    }

    private int countSignals(List<SectorStockResponse> stocks, SignalType signal) {
        return (int) stocks.stream()
                .filter(stock -> stock.getSignal() == signal)
                .count();
    }

    private String determineSectorSignal(
            BigDecimal averageScore,
            int buyCount,
            int sellCount,
            int warningCount,
            String sectorRiskLevel
    ) {
        int negativeCount = sellCount + warningCount;

        if (warningCount >= 2 || "HIGH".equals(sectorRiskLevel)) {
            return "HIGH_RISK";
        }
        if (averageScore.compareTo(BigDecimal.valueOf(70)) >= 0 && buyCount > negativeCount) {
            return "STRONG";
        }
        if (averageScore.compareTo(BigDecimal.valueOf(45)) < 0 || negativeCount > buyCount) {
            return "WEAK";
        }

        return "NEUTRAL";
    }

    private RiskLevel determineSectorRisk(BigDecimal averageVolatility, int highRiskCount, int warningCount) {
        if (averageVolatility.compareTo(BigDecimal.valueOf(5)) > 0 || highRiskCount >= 2 || warningCount >= 2) {
            return RiskLevel.HIGH;
        }
        if (averageVolatility.compareTo(BigDecimal.valueOf(2)) > 0 || highRiskCount == 1 || warningCount == 1) {
            return RiskLevel.MEDIUM;
        }

        return RiskLevel.LOW;
    }

    private String buildSectorSummary(
            String sectorName,
            String sectorSignal,
            BigDecimal averageScore,
            String topStock,
            String weakestStock,
            boolean partialData
    ) {
        String summary = sectorName + " is currently ranked as " + sectorSignal
                + " with an average technical score of " + averageScore
                + ". Top stock: " + (topStock == null ? "N/A" : topStock)
                + ". Weakest stock: " + (weakestStock == null ? "N/A" : weakestStock) + ".";
        if (partialData) {
            return summary + " Some stocks could not be analyzed, so this summary uses partial data.";
        }
        return summary;
    }

    private BigDecimal scoreForSorting(SectorComparisonResponse sector) {
        return sector.getAverageScore() == null ? BigDecimal.valueOf(-1) : sector.getAverageScore();
    }

    private Integer stockScoreForSorting(SectorStockResponse stock) {
        return stock.getScore() == null ? -1 : stock.getScore();
    }

    private String buildSectorErrorMessage(int successfulStockCount, int failedStockCount) {
        if (failedStockCount == 0) {
            return null;
        }
        if (successfulStockCount == 0) {
            return "Sector data unavailable due to API limit or missing data.";
        }
        return "Some stocks could not be analyzed because the API limit was reached or data was unavailable.";
    }
}
