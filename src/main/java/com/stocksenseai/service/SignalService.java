package com.stocksenseai.service;

import com.stocksenseai.dto.SignalResult;
import com.stocksenseai.model.RiskLevel;
import com.stocksenseai.model.SignalType;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;

@Service
public class SignalService {

    private static final BigDecimal RSI_NEUTRAL_LOW = BigDecimal.valueOf(40);
    private static final BigDecimal RSI_NEUTRAL_HIGH = BigDecimal.valueOf(70);
    private static final BigDecimal RSI_MEDIUM_RISK = BigDecimal.valueOf(60);
    private static final BigDecimal HIGH_VOLATILITY = BigDecimal.valueOf(5);
    private static final BigDecimal MEDIUM_VOLATILITY = BigDecimal.valueOf(2);
    private static final BigDecimal FAR_BELOW_MA50_PERCENT = BigDecimal.valueOf(0.90);

    public SignalResult generateSignal(
            BigDecimal currentPrice,
            BigDecimal movingAverage20,
            BigDecimal movingAverage50,
            BigDecimal rsi,
            BigDecimal volatilityPercent,
            BigDecimal forecastPrice,
            String trendDirection
    ) {
        if (hasMissingRequiredData(currentPrice, movingAverage20, movingAverage50, rsi, volatilityPercent, forecastPrice, trendDirection)) {
            return new SignalResult(
                    SignalType.HOLD,
                    RiskLevel.MEDIUM,
                    "Not enough data for a strong signal."
            );
        }

        if (isWarning(currentPrice, movingAverage50, rsi, volatilityPercent, trendDirection)) {
            return new SignalResult(SignalType.WARNING, RiskLevel.HIGH, buildWarningExplanation(rsi, volatilityPercent, trendDirection));
        }

        if (isBuy(currentPrice, movingAverage20, movingAverage50, rsi, volatilityPercent, trendDirection)) {
            return new SignalResult(SignalType.BUY, calculateRiskLevel(rsi, volatilityPercent, trendDirection), buildBuyExplanation());
        }

        if (isSell(currentPrice, movingAverage20, movingAverage50, forecastPrice, trendDirection)) {
            return new SignalResult(SignalType.SELL, calculateRiskLevel(rsi, volatilityPercent, trendDirection), buildSellExplanation());
        }

        return new SignalResult(
                SignalType.HOLD,
                calculateRiskLevel(rsi, volatilityPercent, trendDirection),
                "The stock has mixed indicators or a sideways trend, so there is no strong buy, sell, or warning signal."
        );
    }

    private boolean hasMissingRequiredData(
            BigDecimal currentPrice,
            BigDecimal movingAverage20,
            BigDecimal movingAverage50,
            BigDecimal rsi,
            BigDecimal volatilityPercent,
            BigDecimal forecastPrice,
            String trendDirection
    ) {
        return currentPrice == null
                || movingAverage20 == null
                || movingAverage50 == null
                || rsi == null
                || volatilityPercent == null
                || forecastPrice == null
                || trendDirection == null
                || trendDirection.isBlank();
    }

    private boolean isWarning(
            BigDecimal currentPrice,
            BigDecimal movingAverage50,
            BigDecimal rsi,
            BigDecimal volatilityPercent,
            String trendDirection
    ) {
        boolean rsiTooHigh = rsi.compareTo(RSI_NEUTRAL_HIGH) > 0;
        boolean volatilityTooHigh = volatilityPercent.compareTo(HIGH_VOLATILITY) > 0;
        boolean priceFarBelowMa50 = currentPrice.compareTo(movingAverage50.multiply(FAR_BELOW_MA50_PERCENT)) < 0;
        boolean downwardWithHighRsi = "DOWNWARD".equals(trendDirection) && rsi.compareTo(RSI_MEDIUM_RISK) > 0;

        return rsiTooHigh || volatilityTooHigh || priceFarBelowMa50 || downwardWithHighRsi;
    }

    private boolean isBuy(
            BigDecimal currentPrice,
            BigDecimal movingAverage20,
            BigDecimal movingAverage50,
            BigDecimal rsi,
            BigDecimal volatilityPercent,
            String trendDirection
    ) {
        return currentPrice.compareTo(movingAverage50) > 0
                && movingAverage20.compareTo(movingAverage50) > 0
                && rsi.compareTo(RSI_NEUTRAL_LOW) >= 0
                && rsi.compareTo(RSI_NEUTRAL_HIGH) <= 0
                && "UPWARD".equals(trendDirection)
                && volatilityPercent.compareTo(HIGH_VOLATILITY) <= 0;
    }

    private boolean isSell(
            BigDecimal currentPrice,
            BigDecimal movingAverage20,
            BigDecimal movingAverage50,
            BigDecimal forecastPrice,
            String trendDirection
    ) {
        return currentPrice.compareTo(movingAverage50) < 0
                || movingAverage20.compareTo(movingAverage50) < 0
                || "DOWNWARD".equals(trendDirection)
                || forecastPrice.compareTo(currentPrice) < 0;
    }

    private RiskLevel calculateRiskLevel(BigDecimal rsi, BigDecimal volatilityPercent, String trendDirection) {
        if (rsi.compareTo(RSI_NEUTRAL_HIGH) > 0
                || volatilityPercent.compareTo(HIGH_VOLATILITY) > 0
                || "DOWNWARD".equals(trendDirection)) {
            return RiskLevel.HIGH;
        }

        if (rsi.compareTo(RSI_MEDIUM_RISK) >= 0
                || volatilityPercent.compareTo(MEDIUM_VOLATILITY) >= 0
                || "SIDEWAYS".equals(trendDirection)) {
            return RiskLevel.MEDIUM;
        }

        if (rsi.compareTo(RSI_NEUTRAL_LOW) >= 0
                && volatilityPercent.compareTo(MEDIUM_VOLATILITY) < 0
                && ("UPWARD".equals(trendDirection) || "SIDEWAYS".equals(trendDirection))) {
            return RiskLevel.LOW;
        }

        return RiskLevel.MEDIUM;
    }

    private String buildWarningExplanation(BigDecimal rsi, BigDecimal volatilityPercent, String trendDirection) {
        if (rsi.compareTo(RSI_NEUTRAL_HIGH) > 0) {
            return "The stock shows " + trendDirection.toLowerCase()
                    + " movement, but RSI is above 70, which may indicate overbought conditions. This means the stock may be risky at the current price.";
        }

        if (volatilityPercent.compareTo(HIGH_VOLATILITY) > 0) {
            return "The stock has volatility above 5%, which means recent price movement is unusually unstable.";
        }

        return "The stock shows risk because price or trend conditions are weak compared with the 50-day moving average.";
    }

    private String buildBuyExplanation() {
        return "The stock is trading above its 50-day moving average, the 20-day moving average is above the 50-day moving average, and the trend is upward.";
    }

    private String buildSellExplanation() {
        return "The stock has bearish signals such as price below the 50-day moving average, a weaker 20-day moving average, downward trend, or a lower forecast price.";
    }
}
