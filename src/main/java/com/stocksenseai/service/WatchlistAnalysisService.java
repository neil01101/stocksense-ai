package com.stocksenseai.service;

import com.stocksenseai.dto.HistoricalPriceListResponse;
import com.stocksenseai.dto.StockAnalysisResponse;
import com.stocksenseai.dto.WatchlistAnalysisResponse;
import com.stocksenseai.model.AppUser;
import com.stocksenseai.model.WatchlistItem;
import com.stocksenseai.repository.WatchlistRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class WatchlistAnalysisService {

    private static final int DEFAULT_ANALYSIS_DAYS = 100;

    private final WatchlistRepository watchlistRepository;
    private final StockDataService stockDataService;
    private final StockAnalysisService stockAnalysisService;
    private final RecommendationScoreService recommendationScoreService;
    private final CurrentUserService currentUserService;

    public WatchlistAnalysisService(
            WatchlistRepository watchlistRepository,
            StockDataService stockDataService,
            StockAnalysisService stockAnalysisService,
            RecommendationScoreService recommendationScoreService,
            CurrentUserService currentUserService
    ) {
        this.watchlistRepository = watchlistRepository;
        this.stockDataService = stockDataService;
        this.stockAnalysisService = stockAnalysisService;
        this.recommendationScoreService = recommendationScoreService;
        this.currentUserService = currentUserService;
    }

    public List<WatchlistAnalysisResponse> analyzeWatchlist() {
        AppUser user = currentUserService.getCurrentUser();

        return watchlistRepository.findByUserOrderBySymbolAsc(user)
                .stream()
                .map(WatchlistItem::getSymbol)
                .map(this::analyzeSymbolSafely)
                .sorted(Comparator.comparing(WatchlistAnalysisResponse::getScore).reversed())
                .toList();
    }

    private WatchlistAnalysisResponse analyzeSymbolSafely(String symbol) {
        try {
            HistoricalPriceListResponse history = stockDataService.getHistoricalPrices(symbol, DEFAULT_ANALYSIS_DAYS);
            StockAnalysisResponse analysis = stockAnalysisService.analyze(history);
            int score = recommendationScoreService.calculateScore(analysis);

            return WatchlistAnalysisResponse.fromAnalysis(analysis, score);
        } catch (RuntimeException exception) {
            return WatchlistAnalysisResponse.failed(symbol, exception.getMessage());
        }
    }
}
