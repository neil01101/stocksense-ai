package com.stocksenseai.dto;

import java.math.BigDecimal;
import java.util.List;

public class SectorComparisonResponse {

    private Integer rank;
    private String sectorName;
    private BigDecimal averageScore;
    private BigDecimal averageRsi;
    private BigDecimal averageVolatility;
    private BigDecimal averageForecastUpsidePercent;
    private int buyCount;
    private int holdCount;
    private int sellCount;
    private int warningCount;
    private int highRiskCount;
    private String topStock;
    private String weakestStock;
    private String sectorSignal;
    private String sectorRiskLevel;
    private String sectorSummary;
    private int successfulStockCount;
    private int failedStockCount;
    private int totalStockCount;
    private boolean partialData;
    private String sectorErrorMessage;
    private List<SectorStockResponse> stocks;

    public SectorComparisonResponse(
            Integer rank,
            String sectorName,
            BigDecimal averageScore,
            BigDecimal averageRsi,
            BigDecimal averageVolatility,
            BigDecimal averageForecastUpsidePercent,
            int buyCount,
            int holdCount,
            int sellCount,
            int warningCount,
            int highRiskCount,
            String topStock,
            String weakestStock,
            String sectorSignal,
            String sectorRiskLevel,
            String sectorSummary,
            int successfulStockCount,
            int failedStockCount,
            int totalStockCount,
            boolean partialData,
            String sectorErrorMessage,
            List<SectorStockResponse> stocks
    ) {
        this.rank = rank;
        this.sectorName = sectorName;
        this.averageScore = averageScore;
        this.averageRsi = averageRsi;
        this.averageVolatility = averageVolatility;
        this.averageForecastUpsidePercent = averageForecastUpsidePercent;
        this.buyCount = buyCount;
        this.holdCount = holdCount;
        this.sellCount = sellCount;
        this.warningCount = warningCount;
        this.highRiskCount = highRiskCount;
        this.topStock = topStock;
        this.weakestStock = weakestStock;
        this.sectorSignal = sectorSignal;
        this.sectorRiskLevel = sectorRiskLevel;
        this.sectorSummary = sectorSummary;
        this.successfulStockCount = successfulStockCount;
        this.failedStockCount = failedStockCount;
        this.totalStockCount = totalStockCount;
        this.partialData = partialData;
        this.sectorErrorMessage = sectorErrorMessage;
        this.stocks = stocks;
    }

    public Integer getRank() {
        return rank;
    }

    public void setRank(Integer rank) {
        this.rank = rank;
    }

    public String getSectorName() {
        return sectorName;
    }

    public BigDecimal getAverageScore() {
        return averageScore;
    }

    public BigDecimal getAverageRsi() {
        return averageRsi;
    }

    public BigDecimal getAverageVolatility() {
        return averageVolatility;
    }

    public BigDecimal getAverageForecastUpsidePercent() {
        return averageForecastUpsidePercent;
    }

    public int getBuyCount() {
        return buyCount;
    }

    public int getHoldCount() {
        return holdCount;
    }

    public int getSellCount() {
        return sellCount;
    }

    public int getWarningCount() {
        return warningCount;
    }

    public int getHighRiskCount() {
        return highRiskCount;
    }

    public String getTopStock() {
        return topStock;
    }

    public String getWeakestStock() {
        return weakestStock;
    }

    public String getSectorSignal() {
        return sectorSignal;
    }

    public String getSectorRiskLevel() {
        return sectorRiskLevel;
    }

    public String getSectorSummary() {
        return sectorSummary;
    }

    public int getSuccessfulStockCount() {
        return successfulStockCount;
    }

    public int getFailedStockCount() {
        return failedStockCount;
    }

    public int getTotalStockCount() {
        return totalStockCount;
    }

    public boolean isPartialData() {
        return partialData;
    }

    public String getSectorErrorMessage() {
        return sectorErrorMessage;
    }

    public List<SectorStockResponse> getStocks() {
        return stocks;
    }
}
