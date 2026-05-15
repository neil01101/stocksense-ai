package com.stocksenseai.dto;

import com.stocksenseai.model.RiskLevel;
import com.stocksenseai.model.SignalType;

public class SignalResult {

    private SignalType signal;
    private RiskLevel riskLevel;
    private String explanation;

    public SignalResult(SignalType signal, RiskLevel riskLevel, String explanation) {
        this.signal = signal;
        this.riskLevel = riskLevel;
        this.explanation = explanation;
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

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }
}
