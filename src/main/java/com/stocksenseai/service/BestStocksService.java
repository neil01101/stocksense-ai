package com.stocksenseai.service;

import com.stocksenseai.dto.BestStocksResponse;
import com.stocksenseai.dto.BestStockResponse;
import com.stocksenseai.dto.HistoricalPriceListResponse;
import com.stocksenseai.dto.StockAnalysisResponse;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class BestStocksService {

    private static final int DEFAULT_ANALYSIS_DAYS = 100;
    private static final int MAX_SYMBOLS = 10;
    private static final int DEFAULT_LIMIT = 10;
    private static final String DISCLAIMER = "This is educational analysis only and not financial advice.";
    private static final List<String> DEFAULT_SYMBOLS = List.of(
            "AAPL",
            "MSFT",
            "TSLA",
            "GOOGL",
            "AMZN",
            "NVDA",
            "META",
            "AMD",
            "NFLX",
            "JPM"
    );

    private final StockDataService stockDataService;
    private final StockAnalysisService stockAnalysisService;
    private final RecommendationScoreService recommendationScoreService;

    public BestStocksService(
            StockDataService stockDataService,
            StockAnalysisService stockAnalysisService,
            RecommendationScoreService recommendationScoreService
    ) {
        this.stockDataService = stockDataService;
        this.stockAnalysisService = stockAnalysisService;
        this.recommendationScoreService = recommendationScoreService;
    }

    public BestStocksResponse getBestStocks(String symbols, Integer limit) {
        int safeLimit = validateLimit(limit);
        List<BestStockResponse> stocks = parseSymbols(symbols)
                .stream()
                .map(this::analyzeSymbolSafely)
                .sorted(Comparator.comparing(BestStockResponse::getScore).reversed())
                .limit(safeLimit)
                .toList();

        for (int index = 0; index < stocks.size(); index++) {
            stocks.get(index).setRank(index + 1);
        }

        return new BestStocksResponse(stocks, DISCLAIMER);
    }

    private int validateLimit(Integer limit) {
        if (limit == null) {
            return DEFAULT_LIMIT;
        }

        if (limit < 1) {
            return 1;
        }

        return Math.min(limit, MAX_SYMBOLS);
    }

    private List<String> parseSymbols(String symbols) {
        if (symbols == null || symbols.trim().isEmpty()) {
            return DEFAULT_SYMBOLS;
        }

        Set<String> cleanSymbols = new LinkedHashSet<>();
        Arrays.stream(symbols.split(","))
                .map(String::trim)
                .map(String::toUpperCase)
                .filter(symbol -> !symbol.isBlank())
                .limit(MAX_SYMBOLS)
                .forEach(cleanSymbols::add);

        if (cleanSymbols.isEmpty()) {
            return DEFAULT_SYMBOLS;
        }

        return List.copyOf(cleanSymbols);
    }

    private BestStockResponse analyzeSymbolSafely(String symbol) {
        try {
            HistoricalPriceListResponse history = stockDataService.getHistoricalPrices(symbol, DEFAULT_ANALYSIS_DAYS);
            StockAnalysisResponse analysis = stockAnalysisService.analyze(history);
            int score = recommendationScoreService.calculateScore(analysis);

            return BestStockResponse.fromAnalysis(analysis, score);
        } catch (RuntimeException exception) {
            return BestStockResponse.failed(symbol, exception.getMessage());
        }
    }
}
