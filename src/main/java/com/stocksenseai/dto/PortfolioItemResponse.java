package com.stocksenseai.dto;

import com.stocksenseai.model.RiskLevel;
import com.stocksenseai.model.SignalType;
import java.math.BigDecimal;

public class PortfolioItemResponse {

    private String symbol;
    private BigDecimal quantity;
    private BigDecimal buyPrice;
    private BigDecimal currentPrice;
    private BigDecimal investedAmount;
    private BigDecimal currentValue;
    private BigDecimal profitLoss;
    private BigDecimal profitLossPercent;
    private SignalType signal;
    private RiskLevel riskLevel;

    public PortfolioItemResponse(
            String symbol,
            BigDecimal quantity,
            BigDecimal buyPrice,
            BigDecimal currentPrice,
            BigDecimal investedAmount,
            BigDecimal currentValue,
            BigDecimal profitLoss,
            BigDecimal profitLossPercent,
            SignalType signal,
            RiskLevel riskLevel
    ) {
        this.symbol = symbol;
        this.quantity = quantity;
        this.buyPrice = buyPrice;
        this.currentPrice = currentPrice;
        this.investedAmount = investedAmount;
        this.currentValue = currentValue;
        this.profitLoss = profitLoss;
        this.profitLossPercent = profitLossPercent;
        this.signal = signal;
        this.riskLevel = riskLevel;
    }

    public String getSymbol() {
        return symbol;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getBuyPrice() {
        return buyPrice;
    }

    public BigDecimal getCurrentPrice() {
        return currentPrice;
    }

    public BigDecimal getInvestedAmount() {
        return investedAmount;
    }

    public BigDecimal getCurrentValue() {
        return currentValue;
    }

    public BigDecimal getProfitLoss() {
        return profitLoss;
    }

    public BigDecimal getProfitLossPercent() {
        return profitLossPercent;
    }

    public SignalType getSignal() {
        return signal;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }
}
