package com.stocksenseai.dto;

import java.math.BigDecimal;

public class NewsArticleResponse {

    private String title;
    private String url;
    private String source;
    private String publishedAt;
    private String summary;
    private String sentimentLabel;
    private BigDecimal sentimentScore;

    public NewsArticleResponse(
            String title,
            String url,
            String source,
            String publishedAt,
            String summary,
            String sentimentLabel,
            BigDecimal sentimentScore
    ) {
        this.title = title;
        this.url = url;
        this.source = source;
        this.publishedAt = publishedAt;
        this.summary = summary;
        this.sentimentLabel = sentimentLabel;
        this.sentimentScore = sentimentScore;
    }

    public String getTitle() {
        return title;
    }

    public String getUrl() {
        return url;
    }

    public String getSource() {
        return source;
    }

    public String getPublishedAt() {
        return publishedAt;
    }

    public String getSummary() {
        return summary;
    }

    public String getSentimentLabel() {
        return sentimentLabel;
    }

    public BigDecimal getSentimentScore() {
        return sentimentScore;
    }
}
