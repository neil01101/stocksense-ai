package com.stocksenseai.exception;

import org.springframework.http.HttpStatus;

public class WatchlistException extends RuntimeException {

    private final HttpStatus status;

    public WatchlistException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
