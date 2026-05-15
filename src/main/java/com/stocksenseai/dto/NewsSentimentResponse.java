package com.stocksenseai.dto;

import java.math.BigDecimal;
import java.util.List;

public class NewsSentimentResponse {

    private String symbol;
    private String overallSentiment;
    private BigDecimal overallSentimentScore;
    private int positiveCount;
    private int neutralCount;
    private int negativeCount;
    private int articleCount;
    private List<NewsArticleResponse> articles;
    private String sentimentSummary;
    private String provider;
    private String disclaimer;

    public NewsSentimentResponse(
            String symbol,
            String overallSentiment,
            BigDecimal overallSentimentScore,
            int positiveCount,
            int neutralCount,
            int negativeCount,
            int articleCount,
            List<NewsArticleResponse> articles,
            String sentimentSummary,
            String provider,
            String disclaimer
    ) {
        this.symbol = symbol;
        this.overallSentiment = overallSentiment;
        this.overallSentimentScore = overallSentimentScore;
        this.positiveCount = positiveCount;
        this.neutralCount = neutralCount;
        this.negativeCount = negativeCount;
        this.articleCount = articleCount;
        this.articles = articles;
        this.sentimentSummary = sentimentSummary;
        this.provider = provider;
        this.disclaimer = disclaimer;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getOverallSentiment() {
        return overallSentiment;
    }

    public BigDecimal getOverallSentimentScore() {
        return overallSentimentScore;
    }

    public int getPositiveCount() {
        return positiveCount;
    }

    public int getNeutralCount() {
        return neutralCount;
    }

    public int getNegativeCount() {
        return negativeCount;
    }

    public int getArticleCount() {
        return articleCount;
    }

    public List<NewsArticleResponse> getArticles() {
        return articles;
    }

    public String getSentimentSummary() {
        return sentimentSummary;
    }

    public String getProvider() {
        return provider;
    }

    public String getDisclaimer() {
        return disclaimer;
    }
}
