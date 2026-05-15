package com.stocksenseai.controller;

import com.stocksenseai.dto.BestStocksResponse;
import com.stocksenseai.dto.CompanyFundamentalsResponse;
import com.stocksenseai.dto.HistoricalPriceListResponse;
import com.stocksenseai.dto.MarketPhaseResponse;
import com.stocksenseai.dto.NewsSentimentResponse;
import com.stocksenseai.dto.StockAnalysisResponse;
import com.stocksenseai.dto.StockQuoteResponse;
import com.stocksenseai.dto.StockSummaryResponse;
import com.stocksenseai.service.BestStocksService;
import com.stocksenseai.service.CompanyFundamentalsService;
import com.stocksenseai.service.MarketPhaseService;
import com.stocksenseai.service.NewsSentimentService;
import com.stocksenseai.service.StockAnalysisService;
import com.stocksenseai.service.StockDataService;
import com.stocksenseai.service.StockSummaryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stocks")
public class StockController {

    private final StockDataService stockDataService;
    private final StockAnalysisService stockAnalysisService;
    private final BestStocksService bestStocksService;
    private final NewsSentimentService newsSentimentService;
    private final StockSummaryService stockSummaryService;
    private final CompanyFundamentalsService companyFundamentalsService;
    private final MarketPhaseService marketPhaseService;

    public StockController(
            StockDataService stockDataService,
            StockAnalysisService stockAnalysisService,
            BestStocksService bestStocksService,
            NewsSentimentService newsSentimentService,
            StockSummaryService stockSummaryService,
            CompanyFundamentalsService companyFundamentalsService,
            MarketPhaseService marketPhaseService
    ) {
        this.stockDataService = stockDataService;
        this.stockAnalysisService = stockAnalysisService;
        this.bestStocksService = bestStocksService;
        this.newsSentimentService = newsSentimentService;
        this.stockSummaryService = stockSummaryService;
        this.companyFundamentalsService = companyFundamentalsService;
        this.marketPhaseService = marketPhaseService;
    }

    @GetMapping("/best-today")
    public BestStocksResponse getBestStocksToday(
            @RequestParam(required = false) String symbols,
            @RequestParam(required = false) Integer limit
    ) {
        return bestStocksService.getBestStocks(symbols, limit);
    }

    @GetMapping("/{symbol}")
    public StockQuoteResponse getLatestStockQuote(@PathVariable String symbol) {
        return stockDataService.getLatestQuote(symbol);
    }

    @GetMapping("/{symbol}/history")
    public HistoricalPriceListResponse getHistoricalPrices(
            @PathVariable String symbol,
            @RequestParam(defaultValue = "100") int days
    ) {
        return stockDataService.getHistoricalPrices(symbol, days);
    }

    @GetMapping("/{symbol}/analysis")
    public StockAnalysisResponse getStockAnalysis(
            @PathVariable String symbol,
            @RequestParam(defaultValue = "100") int days
    ) {
        HistoricalPriceListResponse historicalPrices = stockDataService.getHistoricalPrices(symbol, days);

        return stockAnalysisService.analyze(historicalPrices);
    }

    @GetMapping("/{symbol}/news-sentiment")
    public NewsSentimentResponse getNewsSentiment(@PathVariable String symbol) {
        return newsSentimentService.getNewsSentiment(symbol);
    }

    @GetMapping("/{symbol}/summary")
    public StockSummaryResponse getStockSummary(@PathVariable String symbol) {
        return stockSummaryService.getStockSummary(symbol);
    }

    @GetMapping("/{symbol}/fundamentals")
    public CompanyFundamentalsResponse getCompanyFundamentals(@PathVariable String symbol) {
        return companyFundamentalsService.getCompanyFundamentals(symbol);
    }

    @GetMapping("/{symbol}/market-phase")
    public MarketPhaseResponse getMarketPhase(@PathVariable String symbol) {
        return marketPhaseService.getMarketPhase(symbol);
    }
}
