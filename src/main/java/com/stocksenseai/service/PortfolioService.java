package com.stocksenseai.service;

import com.stocksenseai.dto.HistoricalPriceListResponse;
import com.stocksenseai.dto.PortfolioItemResponse;
import com.stocksenseai.dto.PortfolioRequest;
import com.stocksenseai.dto.PortfolioSummaryResponse;
import com.stocksenseai.dto.StockAnalysisResponse;
import com.stocksenseai.exception.PortfolioException;
import com.stocksenseai.model.AppUser;
import com.stocksenseai.model.PortfolioItem;
import com.stocksenseai.repository.PortfolioRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PortfolioService {

    private static final int DEFAULT_ANALYSIS_DAYS = 100;

    private final PortfolioRepository portfolioRepository;
    private final CurrentUserService currentUserService;
    private final StockDataService stockDataService;
    private final StockAnalysisService stockAnalysisService;

    public PortfolioService(
            PortfolioRepository portfolioRepository,
            CurrentUserService currentUserService,
            StockDataService stockDataService,
            StockAnalysisService stockAnalysisService
    ) {
        this.portfolioRepository = portfolioRepository;
        this.currentUserService = currentUserService;
        this.stockDataService = stockDataService;
        this.stockAnalysisService = stockAnalysisService;
    }

    public PortfolioSummaryResponse getPortfolioSummary() {
        AppUser user = currentUserService.getCurrentUser();
        List<PortfolioItemResponse> holdings = portfolioRepository.findByUserOrderBySymbolAsc(user)
                .stream()
                .map(this::toPortfolioItemResponse)
                .toList();

        BigDecimal totalInvested = holdings.stream()
                .map(PortfolioItemResponse::getInvestedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCurrentValue = holdings.stream()
                .map(PortfolioItemResponse::getCurrentValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalProfitLoss = totalCurrentValue.subtract(totalInvested);
        BigDecimal totalProfitLossPercent = calculatePercent(totalProfitLoss, totalInvested);

        return new PortfolioSummaryResponse(
                roundMoney(totalInvested),
                roundMoney(totalCurrentValue),
                roundMoney(totalProfitLoss),
                totalProfitLossPercent,
                holdings
        );
    }

    @Transactional
    public PortfolioSummaryResponse addOrUpdateHolding(PortfolioRequest request) {
        AppUser user = currentUserService.getCurrentUser();
        String cleanSymbol = validateSymbol(request);
        BigDecimal quantity = validatePositiveNumber(request.getQuantity(), "Quantity");
        BigDecimal buyPrice = validatePositiveNumber(request.getBuyPrice(), "Buy price");

        PortfolioItem item = portfolioRepository.findByUserAndSymbol(user, cleanSymbol)
                .orElseGet(() -> new PortfolioItem(cleanSymbol, quantity, buyPrice, user));

        item.setSymbol(cleanSymbol);
        item.setQuantity(quantity);
        item.setBuyPrice(buyPrice);
        item.setUser(user);
        portfolioRepository.save(item);

        return getPortfolioSummary();
    }

    @Transactional
    public PortfolioSummaryResponse removeHolding(String symbol) {
        AppUser user = currentUserService.getCurrentUser();
        String cleanSymbol = validateSymbol(symbol);

        if (!portfolioRepository.existsByUserAndSymbol(user, cleanSymbol)) {
            throw new PortfolioException(
                    cleanSymbol + " was not found in your portfolio.",
                    HttpStatus.NOT_FOUND
            );
        }

        portfolioRepository.deleteByUserAndSymbol(user, cleanSymbol);
        return getPortfolioSummary();
    }

    private PortfolioItemResponse toPortfolioItemResponse(PortfolioItem item) {
        StockAnalysisResponse analysis = analyzeSymbol(item.getSymbol());
        BigDecimal currentPrice = analysis.getCurrentPrice();
        BigDecimal investedAmount = item.getQuantity().multiply(item.getBuyPrice());
        BigDecimal currentValue = item.getQuantity().multiply(currentPrice);
        BigDecimal profitLoss = currentValue.subtract(investedAmount);
        BigDecimal profitLossPercent = calculatePercent(profitLoss, investedAmount);

        return new PortfolioItemResponse(
                item.getSymbol(),
                roundQuantity(item.getQuantity()),
                roundMoney(item.getBuyPrice()),
                roundMoney(currentPrice),
                roundMoney(investedAmount),
                roundMoney(currentValue),
                roundMoney(profitLoss),
                profitLossPercent,
                analysis.getSignal(),
                analysis.getRiskLevel()
        );
    }

    private StockAnalysisResponse analyzeSymbol(String symbol) {
        HistoricalPriceListResponse history = stockDataService.getHistoricalPrices(symbol, DEFAULT_ANALYSIS_DAYS);
        return stockAnalysisService.analyze(history);
    }

    private String validateSymbol(PortfolioRequest request) {
        if (request == null) {
            throw new PortfolioException("Stock symbol, quantity, and buy price are required.", HttpStatus.BAD_REQUEST);
        }

        return validateSymbol(request.getSymbol());
    }

    private String validateSymbol(String symbol) {
        if (symbol == null || symbol.trim().isEmpty()) {
            throw new PortfolioException("Stock symbol is required.", HttpStatus.BAD_REQUEST);
        }

        String cleanSymbol = symbol.trim().toUpperCase();
        if (!cleanSymbol.matches("^[A-Z0-9.\\-]{1,15}$")) {
            throw new PortfolioException(
                    "Invalid stock symbol. Use letters, numbers, dots, or hyphens only.",
                    HttpStatus.BAD_REQUEST
            );
        }

        return cleanSymbol;
    }

    private BigDecimal validatePositiveNumber(BigDecimal value, String fieldName) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new PortfolioException(fieldName + " must be greater than 0.", HttpStatus.BAD_REQUEST);
        }

        return value;
    }

    private BigDecimal calculatePercent(BigDecimal amount, BigDecimal base) {
        if (base == null || base.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }

        return amount.divide(base, 8, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal roundMoney(BigDecimal value) {
        return value.setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal roundQuantity(BigDecimal value) {
        return value.setScale(4, RoundingMode.HALF_UP);
    }
}
