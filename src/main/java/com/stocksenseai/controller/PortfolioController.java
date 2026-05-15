package com.stocksenseai.controller;

import com.stocksenseai.dto.PortfolioRequest;
import com.stocksenseai.dto.PortfolioSummaryResponse;
import com.stocksenseai.service.PortfolioService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/portfolio")
public class PortfolioController {

    private final PortfolioService portfolioService;

    public PortfolioController(PortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    @GetMapping
    public PortfolioSummaryResponse getPortfolio() {
        return portfolioService.getPortfolioSummary();
    }

    @PostMapping
    public PortfolioSummaryResponse addOrUpdateHolding(@RequestBody PortfolioRequest request) {
        return portfolioService.addOrUpdateHolding(request);
    }

    @DeleteMapping("/{symbol}")
    public PortfolioSummaryResponse removeHolding(@PathVariable String symbol) {
        return portfolioService.removeHolding(symbol);
    }
}
