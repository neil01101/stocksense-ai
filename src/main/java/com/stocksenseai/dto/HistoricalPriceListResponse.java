package com.stocksenseai.dto;

import java.util.List;

public class HistoricalPriceListResponse {

    private String symbol;
    private String provider;
    private List<HistoricalPriceResponse> prices;

    public HistoricalPriceListResponse(String symbol, String provider, List<HistoricalPriceResponse> prices) {
        this.symbol = symbol;
        this.provider = provider;
        this.prices = prices;
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public List<HistoricalPriceResponse> getPrices() {
        return prices;
    }

    public void setPrices(List<HistoricalPriceResponse> prices) {
        this.prices = prices;
    }
}
