package com.stocksenseai.service;

import com.stocksenseai.dto.StockAnalysisResponse;
import com.stocksenseai.model.RiskLevel;
import com.stocksenseai.model.SignalType;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;

@Service
public class RecommendationScoreService {

    public int calculateScore(StockAnalysisResponse analysis) {
        int score = 50;

        score += signalPoints(analysis.getSignal());
        score += riskPoints(analysis.getRiskLevel());
        score += trendPoints(analysis.getTrendDirection());
        score += rsiPoints(analysis.getRsi());
        score += volatilityPoints(analysis.getVolatilityPercent());
        score += forecastPoints(analysis.getCurrentPrice(), analysis.getForecastPrice());

        return Math.max(0, Math.min(100, score));
    }

    private int signalPoints(SignalType signal) {
        if (signal == SignalType.BUY) {
            return 25;
        }
        if (signal == SignalType.HOLD) {
            return 5;
        }
        if (signal == SignalType.SELL) {
            return -20;
        }
        if (signal == SignalType.WARNING) {
            return -30;
        }
        return 0;
    }

    private int riskPoints(RiskLevel riskLevel) {
        if (riskLevel == RiskLevel.LOW) {
            return 15;
        }
        if (riskLevel == RiskLevel.MEDIUM) {
            return 0;
        }
        if (riskLevel == RiskLevel.HIGH) {
            return -20;
        }
        return 0;
    }

    private int trendPoints(String trendDirection) {
        if ("UPWARD".equals(trendDirection)) {
            return 10;
        }
        if ("SIDEWAYS".equals(trendDirection)) {
            return 0;
        }
        if ("DOWNWARD".equals(trendDirection)) {
            return -15;
        }
        return 0;
    }

    private int rsiPoints(BigDecimal rsi) {
        if (rsi == null) {
            return 0;
        }
        if (between(rsi, 40, 70)) {
            return 10;
        }
        if (rsi.compareTo(BigDecimal.valueOf(70)) > 0) {
            return -15;
        }
        if (rsi.compareTo(BigDecimal.valueOf(30)) < 0) {
            return -5;
        }
        return 0;
    }

    private int volatilityPoints(BigDecimal volatilityPercent) {
        if (volatilityPercent == null) {
            return 0;
        }
        if (volatilityPercent.compareTo(BigDecimal.valueOf(2)) < 0) {
            return 10;
        }
        if (volatilityPercent.compareTo(BigDecimal.valueOf(5)) > 0) {
            return -20;
        }
        return 0;
    }

    private int forecastPoints(BigDecimal currentPrice, BigDecimal forecastPrice) {
        if (currentPrice == null || forecastPrice == null) {
            return 0;
        }
        if (forecastPrice.compareTo(currentPrice) > 0) {
            return 5;
        }
        if (forecastPrice.compareTo(currentPrice) < 0) {
            return -5;
        }
        return 0;
    }

    private boolean between(BigDecimal value, int low, int high) {
        return value.compareTo(BigDecimal.valueOf(low)) >= 0
                && value.compareTo(BigDecimal.valueOf(high)) <= 0;
    }
}
