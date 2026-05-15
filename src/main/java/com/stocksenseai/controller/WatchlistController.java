package com.stocksenseai.controller;

import com.stocksenseai.dto.WatchlistAnalysisResponse;
import com.stocksenseai.dto.WatchlistRequest;
import com.stocksenseai.dto.WatchlistResponse;
import com.stocksenseai.service.WatchlistAnalysisService;
import com.stocksenseai.service.WatchlistService;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/watchlist")
public class WatchlistController {

    private final WatchlistService watchlistService;
    private final WatchlistAnalysisService watchlistAnalysisService;

    public WatchlistController(
            WatchlistService watchlistService,
            WatchlistAnalysisService watchlistAnalysisService
    ) {
        this.watchlistService = watchlistService;
        this.watchlistAnalysisService = watchlistAnalysisService;
    }

    @GetMapping
    public WatchlistResponse getWatchlist() {
        return watchlistService.getWatchlist();
    }

    @GetMapping("/analysis")
    public List<WatchlistAnalysisResponse> getWatchlistAnalysis() {
        return watchlistAnalysisService.analyzeWatchlist();
    }

    @PostMapping
    public WatchlistResponse addSymbol(@RequestBody WatchlistRequest request) {
        return watchlistService.addSymbol(request.getSymbol());
    }

    @DeleteMapping("/{symbol}")
    public WatchlistResponse removeSymbol(@PathVariable String symbol) {
        return watchlistService.removeSymbol(symbol);
    }
}
