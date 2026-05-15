package com.stocksenseai.dto;

import java.util.List;

public class BestStocksResponse {

    private List<BestStockResponse> stocks;
    private String disclaimer;

    public BestStocksResponse(List<BestStockResponse> stocks, String disclaimer) {
        this.stocks = stocks;
        this.disclaimer = disclaimer;
    }

    public List<BestStockResponse> getStocks() {
        return stocks;
    }

    public void setStocks(List<BestStockResponse> stocks) {
        this.stocks = stocks;
    }

    public String getDisclaimer() {
        return disclaimer;
    }

    public void setDisclaimer(String disclaimer) {
        this.disclaimer = disclaimer;
    }
}
