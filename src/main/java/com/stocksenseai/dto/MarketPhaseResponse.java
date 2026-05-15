package com.stocksenseai.dto;

import java.math.BigDecimal;
import java.util.List;

public class MarketPhaseResponse {

    private String symbol;
    private String marketPhase;
    private String phaseLabel;
    private int phaseScore;
    private int bullishScore;
    private int bearishScore;
    private BigDecimal currentPrice;
    private BigDecimal movingAverage20;
    private BigDecimal movingAverage50;
    private BigDecimal movingAverage200;
    private BigDecimal rsi;
    private BigDecimal volatilityPercent;
    private String trendDirection;
    private BigDecimal forecastPrice;
    private String explanation;
    private List<String> keyBullishFactors;
    private List<String> keyBearishFactors;
    private String disclaimer;
    private String provider;

    public MarketPhaseResponse(
            String symbol,
            String marketPhase,
            String phaseLabel,
            int phaseScore,
            int bullishScore,
            int bearishScore,
            BigDecimal currentPrice,
            BigDecimal movingAverage20,
            BigDecimal movingAverage50,
            BigDecimal movingAverage200,
            BigDecimal rsi,
            BigDecimal volatilityPercent,
            String trendDirection,
            BigDecimal forecastPrice,
            String explanation,
            List<String> keyBullishFactors,
            List<String> keyBearishFactors,
            String disclaimer,
            String provider
    ) {
        this.symbol = symbol;
        this.marketPhase = marketPhase;
        this.phaseLabel = phaseLabel;
        this.phaseScore = phaseScore;
        this.bullishScore = bullishScore;
        this.bearishScore = bearishScore;
        this.currentPrice = currentPrice;
        this.movingAverage20 = movingAverage20;
        this.movingAverage50 = movingAverage50;
        this.movingAverage200 = movingAverage200;
        this.rsi = rsi;
        this.volatilityPercent = volatilityPercent;
        this.trendDirection = trendDirection;
        this.forecastPrice = forecastPrice;
        this.explanation = explanation;
        this.keyBullishFactors = keyBullishFactors;
        this.keyBearishFactors = keyBearishFactors;
        this.disclaimer = disclaimer;
        this.provider = provider;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getMarketPhase() {
        return marketPhase;
    }

    public String getPhaseLabel() {
        return phaseLabel;
    }

    public int getPhaseScore() {
        return phaseScore;
    }

    public int getBullishScore() {
        return bullishScore;
    }

    public int getBearishScore() {
        return bearishScore;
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

    public BigDecimal getMovingAverage200() {
        return movingAverage200;
    }

    public BigDecimal getRsi() {
        return rsi;
    }

    public BigDecimal getVolatilityPercent() {
        return volatilityPercent;
    }

    public String getTrendDirection() {
        return trendDirection;
    }

    public BigDecimal getForecastPrice() {
        return forecastPrice;
    }

    public String getExplanation() {
        return explanation;
    }

    public List<String> getKeyBullishFactors() {
        return keyBullishFactors;
    }

    public List<String> getKeyBearishFactors() {
        return keyBearishFactors;
    }

    public String getDisclaimer() {
        return disclaimer;
    }

    public String getProvider() {
        return provider;
    }
}
