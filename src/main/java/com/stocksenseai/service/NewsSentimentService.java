package com.stocksenseai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.stocksenseai.dto.NewsArticleResponse;
import com.stocksenseai.dto.NewsSentimentResponse;
import com.stocksenseai.exception.StockDataException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class NewsSentimentService {

    private static final String ALPHA_VANTAGE_URL = "https://www.alphavantage.co/query";
    private static final String API_KEY_PLACEHOLDER = "YOUR_API_KEY_HERE";
    private static final String DISCLAIMER = "This is educational analysis only and not financial advice.";
    private static final Duration CACHE_DURATION = Duration.ofMinutes(30);
    private static final int MAX_ARTICLES = 10;

    private final RestTemplate restTemplate;
    private final String apiKey;
    private final String apiProvider;
    private final boolean demoMode;
    private final Map<String, CacheEntry<NewsSentimentResponse>> newsCache = new ConcurrentHashMap<>();

    public NewsSentimentService(
            RestTemplate restTemplate,
            @Value("${stock.api.key:}") String apiKey,
            @Value("${stock.api.provider:alphavantage}") String apiProvider,
            @Value("${stock.api.demo-mode:false}") boolean demoMode
    ) {
        this.restTemplate = restTemplate;
        this.apiKey = apiKey;
        this.apiProvider = apiProvider;
        this.demoMode = demoMode;
    }

    public NewsSentimentResponse getNewsSentiment(String symbol) {
        String cleanSymbol = validateSymbol(symbol);
        NewsSentimentResponse cachedResponse = getCachedValue(cleanSymbol);
        if (cachedResponse != null) {
            return cachedResponse;
        }

        NewsSentimentResponse response;
        if (demoMode) {
            response = createDemoNewsSentiment(cleanSymbol);
        } else {
            validateApiSettings();
            JsonNode apiResponse = fetchAlphaVantageNews(cleanSymbol);
            checkForApiErrors(apiResponse);
            response = mapToNewsSentiment(cleanSymbol, apiResponse);
        }

        newsCache.put(cleanSymbol, new CacheEntry<>(response, Instant.now()));
        return response;
    }

    private String validateSymbol(String symbol) {
        if (symbol == null || symbol.trim().isEmpty()) {
            throw new StockDataException("Stock symbol is required.", HttpStatus.BAD_REQUEST);
        }

        String cleanSymbol = symbol.trim().toUpperCase();
        if (!cleanSymbol.matches("^[A-Z0-9.\\-]{1,15}$")) {
            throw new StockDataException(
                    "Invalid stock symbol. Use letters, numbers, dots, or hyphens only.",
                    HttpStatus.BAD_REQUEST
            );
        }

        return cleanSymbol;
    }

    private void validateApiSettings() {
        if (!"alphavantage".equalsIgnoreCase(apiProvider)) {
            throw new StockDataException(
                    "Unsupported news API provider: " + apiProvider,
                    HttpStatus.BAD_REQUEST
            );
        }

        if (apiKey == null || apiKey.isBlank() || API_KEY_PLACEHOLDER.equals(apiKey)) {
            throw new StockDataException(
                    "Stock API key is missing. Add your Alpha Vantage key to stock.api.key in application.properties.",
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }
    }

    private JsonNode fetchAlphaVantageNews(String symbol) {
        String url = UriComponentsBuilder
                .fromHttpUrl(ALPHA_VANTAGE_URL)
                .queryParam("function", "NEWS_SENTIMENT")
                .queryParam("tickers", symbol)
                .queryParam("limit", MAX_ARTICLES)
                .queryParam("apikey", apiKey)
                .toUriString();

        try {
            JsonNode response = restTemplate.getForObject(url, JsonNode.class);
            if (response == null || response.isEmpty()) {
                throw new StockDataException("The news provider returned an empty response.", HttpStatus.BAD_GATEWAY);
            }
            return response;
        } catch (RestClientException exception) {
            throw new StockDataException(
                    "Unable to connect to the news provider. Please try again later.",
                    HttpStatus.BAD_GATEWAY
            );
        }
    }

    private void checkForApiErrors(JsonNode response) {
        if (response.has("Error Message")) {
            throw new StockDataException(
                    "Invalid stock symbol or news request. Please check the symbol and try again.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (response.has("Note")) {
            throw new StockDataException(
                    "News provider limit reached. Try again later or enable demo mode.",
                    HttpStatus.TOO_MANY_REQUESTS
            );
        }

        if (response.has("Information")) {
            String message = response.path("Information").asText("");
            if (message.toLowerCase().contains("rate limit")
                    || message.toLowerCase().contains("api rate")
                    || message.toLowerCase().contains("requests per day")) {
                throw new StockDataException(
                        "News provider limit reached. Try again later or enable demo mode.",
                        HttpStatus.TOO_MANY_REQUESTS
                );
            }

            throw new StockDataException(
                    message.isBlank() ? "The news provider returned an informational response." : message,
                    HttpStatus.BAD_GATEWAY
            );
        }
    }

    private NewsSentimentResponse mapToNewsSentiment(String symbol, JsonNode response) {
        JsonNode feed = response.path("feed");
        if (!feed.isArray() || feed.isEmpty()) {
            throw new StockDataException("No recent news found for this stock.", HttpStatus.NOT_FOUND);
        }

        List<NewsArticleResponse> articles = new ArrayList<>();
        for (JsonNode articleNode : feed) {
            if (articles.size() >= MAX_ARTICLES) {
                break;
            }
            articles.add(mapArticle(articleNode));
        }

        if (articles.isEmpty()) {
            throw new StockDataException("No recent news found for this stock.", HttpStatus.NOT_FOUND);
        }

        return buildResponse(symbol, articles, apiProvider.toLowerCase());
    }

    private NewsArticleResponse mapArticle(JsonNode articleNode) {
        BigDecimal score = decimalOrZero(articleNode.path("overall_sentiment_score").asText(""));
        String label = normalizeSentimentLabel(articleNode.path("overall_sentiment_label").asText("Neutral"), score);

        return new NewsArticleResponse(
                textOrFallback(articleNode, "title", "Untitled news article"),
                textOrFallback(articleNode, "url", ""),
                textOrFallback(articleNode, "source", "Unknown source"),
                textOrFallback(articleNode, "time_published", ""),
                textOrFallback(articleNode, "summary", "No summary available."),
                label,
                score
        );
    }

    private String normalizeSentimentLabel(String rawLabel, BigDecimal score) {
        String label = rawLabel == null ? "" : rawLabel.toLowerCase();
        if (label.contains("bullish") || score.compareTo(BigDecimal.valueOf(0.15)) > 0) {
            return "POSITIVE";
        }
        if (label.contains("bearish") || score.compareTo(BigDecimal.valueOf(-0.15)) < 0) {
            return "NEGATIVE";
        }
        return "NEUTRAL";
    }

    private NewsSentimentResponse buildResponse(String symbol, List<NewsArticleResponse> articles, String provider) {
        int positiveCount = countArticles(articles, "POSITIVE");
        int neutralCount = countArticles(articles, "NEUTRAL");
        int negativeCount = countArticles(articles, "NEGATIVE");
        BigDecimal overallScore = articles.stream()
                .map(NewsArticleResponse::getSentimentScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(articles.size()), 4, RoundingMode.HALF_UP);
        String overallSentiment = determineOverallSentiment(positiveCount, neutralCount, negativeCount);

        return new NewsSentimentResponse(
                symbol,
                overallSentiment,
                overallScore,
                positiveCount,
                neutralCount,
                negativeCount,
                articles.size(),
                articles,
                buildSentimentSummary(symbol, overallSentiment, articles.size()),
                provider,
                DISCLAIMER
        );
    }

    private String determineOverallSentiment(int positiveCount, int neutralCount, int negativeCount) {
        if (positiveCount > negativeCount && positiveCount > neutralCount) {
            return "POSITIVE";
        }
        if (negativeCount > positiveCount && negativeCount > neutralCount) {
            return "NEGATIVE";
        }
        if (positiveCount > 0 && negativeCount > 0) {
            return "MIXED";
        }
        return "NEUTRAL";
    }

    private String buildSentimentSummary(String symbol, String overallSentiment, int articleCount) {
        String tone = switch (overallSentiment) {
            case "POSITIVE" -> "mostly positive";
            case "NEGATIVE" -> "mostly negative";
            case "MIXED" -> "mixed";
            default -> "mostly neutral";
        };

        return "Recent news sentiment for " + symbol + " is " + tone
                + " based on " + articleCount + " recent articles. This may reflect current market tone, "
                + "but it should not be used alone for investment decisions.";
    }

    private int countArticles(List<NewsArticleResponse> articles, String label) {
        return (int) articles.stream()
                .filter(article -> label.equals(article.getSentimentLabel()))
                .count();
    }

    private NewsSentimentResponse createDemoNewsSentiment(String symbol) {
        List<NewsArticleResponse> articles = List.of(
                demoArticle(symbol, "Analysts review " + symbol + " growth outlook", "Market Daily", "POSITIVE", BigDecimal.valueOf(0.28)),
                demoArticle(symbol, symbol + " faces mixed market reaction after recent updates", "Finance Wire", "NEUTRAL", BigDecimal.valueOf(0.04)),
                demoArticle(symbol, "Investors watch valuation and demand trends for " + symbol, "Investor Brief", "NEGATIVE", BigDecimal.valueOf(-0.18)),
                demoArticle(symbol, symbol + " remains in focus as sector momentum shifts", "Trading Desk", "POSITIVE", BigDecimal.valueOf(0.22)),
                demoArticle(symbol, "Market participants weigh risks and opportunities for " + symbol, "Equity Notes", "NEUTRAL", BigDecimal.ZERO)
        );

        return buildResponse(symbol, articles, "demo");
    }

    private NewsArticleResponse demoArticle(
            String symbol,
            String title,
            String source,
            String sentimentLabel,
            BigDecimal sentimentScore
    ) {
        return new NewsArticleResponse(
                title,
                "https://example.com/stocksense-demo-news/" + symbol.toLowerCase(),
                source,
                Instant.now().toString(),
                "Demo news item for " + symbol + " used when demo mode is enabled.",
                sentimentLabel,
                sentimentScore
        );
    }

    private String textOrFallback(JsonNode node, String fieldName, String fallback) {
        String value = node.path(fieldName).asText("");
        return value.isBlank() ? fallback : value;
    }

    private BigDecimal decimalOrZero(String value) {
        try {
            return new BigDecimal(value).setScale(4, RoundingMode.HALF_UP);
        } catch (NumberFormatException exception) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }
    }

    private NewsSentimentResponse getCachedValue(String symbol) {
        CacheEntry<NewsSentimentResponse> entry = newsCache.get(symbol);
        if (entry == null) {
            return null;
        }

        if (Duration.between(entry.createdAt(), Instant.now()).compareTo(CACHE_DURATION) > 0) {
            newsCache.remove(symbol);
            return null;
        }

        return entry.value();
    }

    private record CacheEntry<T>(T value, Instant createdAt) {
    }
}
