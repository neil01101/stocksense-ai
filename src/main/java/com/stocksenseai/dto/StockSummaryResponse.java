package com.stocksenseai.dto;

import com.stocksenseai.model.RiskLevel;
import com.stocksenseai.model.SignalType;
import java.util.List;

public class StockSummaryResponse {

    private String symbol;
    private String summaryTitle;
    private String overallSummary;
    private String technicalSummary;
    private String riskSummary;
    private String newsSummary;
    private String actionSummary;
    private List<String> keyStrengths;
    private List<String> keyRisks;
    private SignalType signal;
    private RiskLevel riskLevel;
    private String trendDirection;
    private String overallSentiment;
    private String disclaimer;
    private String provider;

    public StockSummaryResponse(
            String symbol,
            String summaryTitle,
            String overallSummary,
            String technicalSummary,
            String riskSummary,
            String newsSummary,
            String actionSummary,
            List<String> keyStrengths,
            List<String> keyRisks,
            SignalType signal,
            RiskLevel riskLevel,
            String trendDirection,
            String overallSentiment,
            String disclaimer,
            String provider
    ) {
        this.symbol = symbol;
        this.summaryTitle = summaryTitle;
        this.overallSummary = overallSummary;
        this.technicalSummary = technicalSummary;
        this.riskSummary = riskSummary;
        this.newsSummary = newsSummary;
        this.actionSummary = actionSummary;
        this.keyStrengths = keyStrengths;
        this.keyRisks = keyRisks;
        this.signal = signal;
        this.riskLevel = riskLevel;
        this.trendDirection = trendDirection;
        this.overallSentiment = overallSentiment;
        this.disclaimer = disclaimer;
        this.provider = provider;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getSummaryTitle() {
        return summaryTitle;
    }

    public String getOverallSummary() {
        return overallSummary;
    }

    public String getTechnicalSummary() {
        return technicalSummary;
    }

    public String getRiskSummary() {
        return riskSummary;
    }

    public String getNewsSummary() {
        return newsSummary;
    }

    public String getActionSummary() {
        return actionSummary;
    }

    public List<String> getKeyStrengths() {
        return keyStrengths;
    }

    public List<String> getKeyRisks() {
        return keyRisks;
    }

    public SignalType getSignal() {
        return signal;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public String getTrendDirection() {
        return trendDirection;
    }

    public String getOverallSentiment() {
        return overallSentiment;
    }

    public String getDisclaimer() {
        return disclaimer;
    }

    public String getProvider() {
        return provider;
    }
}
