package com.stocksenseai.dto;

import com.stocksenseai.model.RiskLevel;
import com.stocksenseai.model.SignalType;
import java.math.BigDecimal;

public class SectorStockResponse {

    private String symbol;
    private BigDecimal currentPrice;
    private BigDecimal rsi;
    private BigDecimal volatilityPercent;
    private BigDecimal forecastPrice;
    private String trendDirection;
    private SignalType signal;
    private RiskLevel riskLevel;
    private Integer score;
    private String signalExplanation;
    private String error;

    public SectorStockResponse(
            String symbol,
            BigDecimal currentPrice,
            BigDecimal rsi,
            BigDecimal volatilityPercent,
            BigDecimal forecastPrice,
            String trendDirection,
            SignalType signal,
            RiskLevel riskLevel,
            Integer score,
            String signalExplanation,
            String error
    ) {
        this.symbol = symbol;
        this.currentPrice = currentPrice;
        this.rsi = rsi;
        this.volatilityPercent = volatilityPercent;
        this.forecastPrice = forecastPrice;
        this.trendDirection = trendDirection;
        this.signal = signal;
        this.riskLevel = riskLevel;
        this.score = score;
        this.signalExplanation = signalExplanation;
        this.error = error;
    }

    public static SectorStockResponse fromAnalysis(StockAnalysisResponse analysis, int score) {
        return new SectorStockResponse(
                analysis.getSymbol(),
                analysis.getCurrentPrice(),
                analysis.getRsi(),
                analysis.getVolatilityPercent(),
                analysis.getForecastPrice(),
                analysis.getTrendDirection(),
                analysis.getSignal(),
                analysis.getRiskLevel(),
                score,
                analysis.getSignalExplanation(),
                null
        );
    }

    public static SectorStockResponse failed(String symbol, String error) {
        return new SectorStockResponse(symbol, null, null, null, null, null, null, null, null, null, error);
    }

    public String getSymbol() {
        return symbol;
    }

    public BigDecimal getCurrentPrice() {
        return currentPrice;
    }

    public BigDecimal getRsi() {
        return rsi;
    }

    public BigDecimal getVolatilityPercent() {
        return volatilityPercent;
    }

    public BigDecimal getForecastPrice() {
        return forecastPrice;
    }

    public String getTrendDirection() {
        return trendDirection;
    }

    public SignalType getSignal() {
        return signal;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public Integer getScore() {
        return score;
    }

    public String getSignalExplanation() {
        return signalExplanation;
    }

    public String getError() {
        return error;
    }
}
