package com.stocksenseai.service;

import com.stocksenseai.dto.HistoricalPriceListResponse;
import com.stocksenseai.dto.HistoricalPriceResponse;
import com.stocksenseai.dto.SignalResult;
import com.stocksenseai.dto.StockAnalysisResponse;
import com.stocksenseai.exception.StockDataException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class StockAnalysisService {

    private static final int RSI_PERIODS = 14;
    private static final int VOLATILITY_PERIODS = 30;
    private static final int FORECAST_WINDOW = 10;
    private static final String DISCLAIMER = "This is educational analysis only and not financial advice.";

    private final SignalService signalService;

    public StockAnalysisService(SignalService signalService) {
        this.signalService = signalService;
    }

    public StockAnalysisResponse analyze(HistoricalPriceListResponse historicalPrices) {
        List<HistoricalPriceResponse> prices = new ArrayList<>(historicalPrices.getPrices());
        prices.sort(Comparator.comparing(HistoricalPriceResponse::getDate));

        if (prices.size() < RSI_PERIODS + 1) {
            throw new StockDataException(
                    "Not enough historical data to calculate analysis. At least 15 daily prices are required.",
                    HttpStatus.UNPROCESSABLE_ENTITY
            );
        }

        List<BigDecimal> closingPrices = prices.stream()
                .map(HistoricalPriceResponse::getClosePrice)
                .toList();
        BigDecimal currentPrice = closingPrices.get(closingPrices.size() - 1);

        BigDecimal movingAverage20 = calculateMovingAverage(closingPrices, 20);
        BigDecimal movingAverage50 = calculateMovingAverage(closingPrices, 50);
        BigDecimal rsi = calculateRsi(closingPrices);
        BigDecimal volatilityPercent = calculateVolatilityPercent(closingPrices);
        ForecastResult forecast = calculateForecast(currentPrice, closingPrices);
        SignalResult signal = signalService.generateSignal(
                currentPrice,
                movingAverage20,
                movingAverage50,
                rsi,
                volatilityPercent,
                forecast.forecastPrice(),
                forecast.trendDirection()
        );

        return new StockAnalysisResponse(
                historicalPrices.getSymbol(),
                currentPrice,
                movingAverage20,
                movingAverage50,
                rsi,
                volatilityPercent,
                forecast.forecastPrice(),
                forecast.trendDirection(),
                buildAnalysisSummary(forecast.trendDirection(), rsi, volatilityPercent),
                signal.getSignal(),
                signal.getRiskLevel(),
                signal.getExplanation(),
                historicalPrices.getProvider(),
                DISCLAIMER
        );
    }

    private BigDecimal calculateMovingAverage(List<BigDecimal> closingPrices, int days) {
        if (closingPrices.size() < days) {
            return null;
        }

        List<BigDecimal> latestPrices = closingPrices.subList(closingPrices.size() - days, closingPrices.size());
        BigDecimal total = latestPrices.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return total.divide(BigDecimal.valueOf(days), 4, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateRsi(List<BigDecimal> closingPrices) {
        BigDecimal totalGain = BigDecimal.ZERO;
        BigDecimal totalLoss = BigDecimal.ZERO;
        int startIndex = closingPrices.size() - RSI_PERIODS - 1;

        for (int index = startIndex + 1; index < closingPrices.size(); index++) {
            BigDecimal change = closingPrices.get(index).subtract(closingPrices.get(index - 1));

            if (change.compareTo(BigDecimal.ZERO) > 0) {
                totalGain = totalGain.add(change);
            } else {
                totalLoss = totalLoss.add(change.abs());
            }
        }

        BigDecimal averageGain = totalGain.divide(BigDecimal.valueOf(RSI_PERIODS), 8, RoundingMode.HALF_UP);
        BigDecimal averageLoss = totalLoss.divide(BigDecimal.valueOf(RSI_PERIODS), 8, RoundingMode.HALF_UP);

        if (averageGain.compareTo(BigDecimal.ZERO) == 0 && averageLoss.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.valueOf(50).setScale(4, RoundingMode.HALF_UP);
        }

        if (averageLoss.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.valueOf(100).setScale(4, RoundingMode.HALF_UP);
        }

        BigDecimal relativeStrength = averageGain.divide(averageLoss, 8, RoundingMode.HALF_UP);
        BigDecimal rsi = BigDecimal.valueOf(100).subtract(
                BigDecimal.valueOf(100).divide(BigDecimal.ONE.add(relativeStrength), 8, RoundingMode.HALF_UP)
        );

        return rsi.setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateVolatilityPercent(List<BigDecimal> closingPrices) {
        int periods = Math.min(VOLATILITY_PERIODS, closingPrices.size() - 1);
        List<Double> returns = new ArrayList<>();

        for (int index = closingPrices.size() - periods; index < closingPrices.size(); index++) {
            BigDecimal previousClose = closingPrices.get(index - 1);
            BigDecimal currentClose = closingPrices.get(index);

            if (previousClose.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }

            BigDecimal dailyReturn = currentClose.subtract(previousClose)
                    .divide(previousClose, 8, RoundingMode.HALF_UP);
            returns.add(dailyReturn.doubleValue());
        }

        if (returns.isEmpty()) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }

        double averageReturn = returns.stream()
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0);
        double variance = returns.stream()
                .mapToDouble(value -> Math.pow(value - averageReturn, 2))
                .average()
                .orElse(0);
        double volatilityPercent = Math.sqrt(variance) * 100;

        return BigDecimal.valueOf(volatilityPercent).setScale(4, RoundingMode.HALF_UP);
    }

    private ForecastResult calculateForecast(BigDecimal currentPrice, List<BigDecimal> closingPrices) {
        int window = Math.min(FORECAST_WINDOW, closingPrices.size() / 2);
        BigDecimal olderAverage = average(closingPrices.subList(closingPrices.size() - (window * 2), closingPrices.size() - window));
        BigDecimal recentAverage = average(closingPrices.subList(closingPrices.size() - window, closingPrices.size()));

        if (olderAverage.compareTo(BigDecimal.ZERO) == 0) {
            return new ForecastResult(round(currentPrice), "SIDEWAYS");
        }

        BigDecimal trendChange = recentAverage.subtract(olderAverage)
                .divide(olderAverage, 8, RoundingMode.HALF_UP);
        BigDecimal sidewaysThreshold = BigDecimal.valueOf(0.005);

        if (trendChange.abs().compareTo(sidewaysThreshold) < 0) {
            return new ForecastResult(round(currentPrice), "SIDEWAYS");
        }

        BigDecimal maxAdjustment = BigDecimal.valueOf(0.02);
        BigDecimal adjustment = trendChange.divide(BigDecimal.valueOf(2), 8, RoundingMode.HALF_UP);

        if (adjustment.compareTo(maxAdjustment) > 0) {
            adjustment = maxAdjustment;
        } else if (adjustment.compareTo(maxAdjustment.negate()) < 0) {
            adjustment = maxAdjustment.negate();
        }

        BigDecimal forecastPrice = currentPrice.multiply(BigDecimal.ONE.add(adjustment));
        String direction = adjustment.compareTo(BigDecimal.ZERO) > 0 ? "UPWARD" : "DOWNWARD";

        return new ForecastResult(round(forecastPrice), direction);
    }

    private BigDecimal average(List<BigDecimal> values) {
        BigDecimal total = values.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return total.divide(BigDecimal.valueOf(values.size()), 8, RoundingMode.HALF_UP);
    }

    private String buildAnalysisSummary(String trendDirection, BigDecimal rsi, BigDecimal volatilityPercent) {
        String article = "UPWARD".equals(trendDirection) ? "an" : "a";

        return "The stock is showing " + article + " " + trendDirection.toLowerCase()
                + " trend based on recent closing prices. RSI is " + rsi
                + " and recent volatility is " + volatilityPercent + "%.";
    }

    private BigDecimal round(BigDecimal value) {
        return value.setScale(4, RoundingMode.HALF_UP);
    }

    private record ForecastResult(BigDecimal forecastPrice, String trendDirection) {
    }
}
