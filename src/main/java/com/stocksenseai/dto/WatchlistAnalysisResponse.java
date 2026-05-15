package com.stocksenseai.dto;

import com.stocksenseai.model.RiskLevel;
import com.stocksenseai.model.SignalType;
import java.math.BigDecimal;

public class WatchlistAnalysisResponse {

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
    private String signalExplanation;
    private Integer score;
    private String provider;
    private String disclaimer;
    private String error;

    public WatchlistAnalysisResponse(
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
            String signalExplanation,
            Integer score,
            String provider,
            String disclaimer,
            String error
    ) {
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
        this.signalExplanation = signalExplanation;
        this.score = score;
        this.provider = provider;
        this.disclaimer = disclaimer;
        this.error = error;
    }

    public static WatchlistAnalysisResponse fromAnalysis(StockAnalysisResponse analysis, int score) {
        return new WatchlistAnalysisResponse(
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
                analysis.getSignalExplanation(),
                score,
                analysis.getProvider(),
                analysis.getDisclaimer(),
                null
        );
    }

    public static WatchlistAnalysisResponse failed(String symbol, String error) {
        return new WatchlistAnalysisResponse(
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
                null,
                0,
                null,
                "This is educational analysis only and not financial advice.",
                error
        );
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public BigDecimal getCurrentPrice() {
        return currentPrice;
    }

    public void setCurrentPrice(BigDecimal currentPrice) {
        this.currentPrice = currentPrice;
    }

    public BigDecimal getMovingAverage20() {
        return movingAverage20;
    }

    public void setMovingAverage20(BigDecimal movingAverage20) {
        this.movingAverage20 = movingAverage20;
    }

    public BigDecimal getMovingAverage50() {
        return movingAverage50;
    }

    public void setMovingAverage50(BigDecimal movingAverage50) {
        this.movingAverage50 = movingAverage50;
    }

    public BigDecimal getRsi() {
        return rsi;
    }

    public void setRsi(BigDecimal rsi) {
        this.rsi = rsi;
    }

    public BigDecimal getVolatilityPercent() {
        return volatilityPercent;
    }

    public void setVolatilityPercent(BigDecimal volatilityPercent) {
        this.volatilityPercent = volatilityPercent;
    }

    public BigDecimal getForecastPrice() {
        return forecastPrice;
    }

    public void setForecastPrice(BigDecimal forecastPrice) {
        this.forecastPrice = forecastPrice;
    }

    public String getTrendDirection() {
        return trendDirection;
    }

    public void setTrendDirection(String trendDirection) {
        this.trendDirection = trendDirection;
    }

    public SignalType getSignal() {
        return signal;
    }

    public void setSignal(SignalType signal) {
        this.signal = signal;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(RiskLevel riskLevel) {
        this.riskLevel = riskLevel;
    }

    public String getSignalExplanation() {
        return signalExplanation;
    }

    public void setSignalExplanation(String signalExplanation) {
        this.signalExplanation = signalExplanation;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getDisclaimer() {
        return disclaimer;
    }

    public void setDisclaimer(String disclaimer) {
        this.disclaimer = disclaimer;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}
