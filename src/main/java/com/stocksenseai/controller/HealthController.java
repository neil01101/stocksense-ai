package com.stocksenseai.controller;

import com.stocksenseai.dto.HealthResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    @GetMapping("/api/health")
    public HealthResponse getHealthStatus() {
        return new HealthResponse(
                "UP",
                "StockSense AI",
                "Backend is running successfully"
        );
    }
}
