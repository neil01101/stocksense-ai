package com.stocksenseai.exception;

import org.springframework.http.HttpStatus;

public class StockDataException extends RuntimeException {

    private final HttpStatus status;

    public StockDataException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
