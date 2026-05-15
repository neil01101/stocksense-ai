package com.stocksenseai.dto;

import java.util.List;

public class WatchlistResponse {

    private List<String> symbols;
    private String symbol;
    private String message;

    public WatchlistResponse(List<String> symbols, String symbol, String message) {
        this.symbols = symbols;
        this.symbol = symbol;
        this.message = message;
    }

    public List<String> getSymbols() {
        return symbols;
    }

    public void setSymbols(List<String> symbols) {
        this.symbols = symbols;
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
