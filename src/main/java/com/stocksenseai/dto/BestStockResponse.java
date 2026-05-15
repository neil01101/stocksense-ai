package com.stocksenseai.dto;

import com.stocksenseai.model.RiskLevel;
import com.stocksenseai.model.SignalType;
import java.math.BigDecimal;

public class BestStockResponse {

    private Integer rank;
    private String symbol;
    private BigDecimal currentPrice;
    private BigDecimal movingAverage20;
    private BigDecimal movingAverage50;
    private BigDecimal rsi;
    private BigDecimal volatilityPercent;
    private BigDecimal forecastPrice;
    private String trendDirection;
    private SignalType signal;
    private RiskLevel riskLevel;
    private Integer score;
    private String signalExplanation;
    private String provider;
    private String error;

    public BestStockResponse() {
    }

    public BestStockResponse(
            Integer rank,
            String symbol,
            BigDecimal currentPrice,
            BigDecimal movingAverage20,
            BigDecimal movingAverage50,
            BigDecimal rsi,
            BigDecimal volatilityPercent,
            BigDecimal forecastPrice,
            String trendDirection,
            SignalType signal,
            RiskLevel riskLevel,
            Integer score,
            String signalExplanation,
            String provider,
            String error
    ) {
        this.rank = rank;
        this.symbol = symbol;
        this.currentPrice = currentPrice;
        this.movingAverage20 = movingAverage20;
        this.movingAverage50 = movingAverage50;
        this.rsi = rsi;
        this.volatilityPercent = volatilityPercent;
        this.forecastPrice = forecastPrice;
        this.trendDirection = trendDirection;
        this.signal = signal;
        this.riskLevel = riskLevel;
        this.score = score;
        this.signalExplanation = signalExplanation;
        this.provider = provider;
        this.error = error;
    }

    public static BestStockResponse fromAnalysis(StockAnalysisResponse analysis, int score) {
        return new BestStockResponse(
                null,
                analysis.getSymbol(),
                analysis.getCurrentPrice(),
                analysis.getMovingAverage20(),
                analysis.getMovingAverage50(),
                analysis.getRsi(),
                analysis.getVolatilityPercent(),
                analysis.getForecastPrice(),
                analysis.getTrendDirection(),
                analysis.getSignal(),
                analysis.getRiskLevel(),
                score,
                analysis.getSignalExplanation(),
                analysis.getProvider(),
                null
        );
    }

    public static BestStockResponse failed(String symbol, String error) {
        return new BestStockResponse(
                null,
                symbol,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                0,
                null,
                null,
                error
        );
    }

    public Integer getRank() {
        return rank;
    }

    public void setRank(Integer rank) {
        this.rank = rank;
    }

    public String getSymbol() {
        return symbol;
    }

    public BigDecimal getCurrentPrice() {
        return currentPrice;
    }

    public BigDecimal getMovingAverage20() {
        return movingAverage20;
    }

    public BigDecimal getMovingAverage50() {
        return movingAverage50;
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

    public String getProvider() {
        return provider;
    }

    public String getError() {
        return error;
    }
}
