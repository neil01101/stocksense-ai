package com.stocksenseai.dto;

import java.math.BigDecimal;
import java.util.List;

public class PortfolioSummaryResponse {

    private BigDecimal totalInvested;
    private BigDecimal totalCurrentValue;
    private BigDecimal totalProfitLoss;
    private BigDecimal totalProfitLossPercent;
    private List<PortfolioItemResponse> holdings;

    public PortfolioSummaryResponse(
            BigDecimal totalInvested,
            BigDecimal totalCurrentValue,
            BigDecimal totalProfitLoss,
            BigDecimal totalProfitLossPercent,
            List<PortfolioItemResponse> holdings
    ) {
        this.totalInvested = totalInvested;
        this.totalCurrentValue = totalCurrentValue;
        this.totalProfitLoss = totalProfitLoss;
        this.totalProfitLossPercent = totalProfitLossPercent;
        this.holdings = holdings;
    }

    public BigDecimal getTotalInvested() {
        return totalInvested;
    }

    public BigDecimal getTotalCurrentValue() {
        return totalCurrentValue;
    }

    public BigDecimal getTotalProfitLoss() {
        return totalProfitLoss;
    }

    public BigDecimal getTotalProfitLossPercent() {
        return totalProfitLossPercent;
    }

    public List<PortfolioItemResponse> getHoldings() {
        return holdings;
    }
}
