package com.stocksenseai.dto;

public class HealthResponse {

    private String status;
    private String app;
    private String message;

    public HealthResponse(String status, String app, String message) {
        this.status = status;
        this.app = app;
        this.message = message;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getApp() {
        return app;
    }

    public void setApp(String app) {
        this.app = app;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
