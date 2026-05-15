package com.stocksenseai.exception;

import org.springframework.http.HttpStatus;

public class PortfolioException extends RuntimeException {

    private final HttpStatus status;

    public PortfolioException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
