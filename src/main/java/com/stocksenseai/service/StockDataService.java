package com.stocksenseai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.stocksenseai.dto.HistoricalPriceListResponse;
import com.stocksenseai.dto.HistoricalPriceResponse;
import com.stocksenseai.dto.StockQuoteResponse;
import com.stocksenseai.exception.StockDataException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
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
public class StockDataService {

    private static final String ALPHA_VANTAGE_URL = "https://www.alphavantage.co/query";
    private static final String API_KEY_PLACEHOLDER = "YOUR_API_KEY_HERE";
    private static final int DEFAULT_HISTORY_DAYS = 100;
    private static final int MAX_HISTORY_DAYS = 500;
    private static final Duration CACHE_DURATION = Duration.ofMinutes(15);
    private static final Map<String, BigDecimal> DEMO_BASE_PRICES = Map.ofEntries(
            Map.entry("AAPL", BigDecimal.valueOf(185)),
            Map.entry("MSFT", BigDecimal.valueOf(420)),
            Map.entry("NVDA", BigDecimal.valueOf(910)),
            Map.entry("AMD", BigDecimal.valueOf(165)),
            Map.entry("META", BigDecimal.valueOf(490)),
            Map.entry("GOOGL", BigDecimal.valueOf(170)),
            Map.entry("AMZN", BigDecimal.valueOf(185)),
            Map.entry("NFLX", BigDecimal.valueOf(620)),
            Map.entry("TSLA", BigDecimal.valueOf(245)),
            Map.entry("MCD", BigDecimal.valueOf(285)),
            Map.entry("NKE", BigDecimal.valueOf(95)),
            Map.entry("JPM", BigDecimal.valueOf(195)),
            Map.entry("BAC", BigDecimal.valueOf(38)),
            Map.entry("GS", BigDecimal.valueOf(430)),
            Map.entry("MS", BigDecimal.valueOf(95)),
            Map.entry("V", BigDecimal.valueOf(280)),
            Map.entry("JNJ", BigDecimal.valueOf(155)),
            Map.entry("PFE", BigDecimal.valueOf(29)),
            Map.entry("UNH", BigDecimal.valueOf(520)),
            Map.entry("ABBV", BigDecimal.valueOf(175)),
            Map.entry("MRK", BigDecimal.valueOf(125)),
            Map.entry("XOM", BigDecimal.valueOf(115)),
            Map.entry("CVX", BigDecimal.valueOf(160)),
            Map.entry("COP", BigDecimal.valueOf(120)),
            Map.entry("SLB", BigDecimal.valueOf(48))
    );

    private final RestTemplate restTemplate;
    private final String apiKey;
    private final String apiProvider;
    private final boolean demoMode;
    private final Map<String, CacheEntry<StockQuoteResponse>> quoteCache = new ConcurrentHashMap<>();
    private final Map<String, CacheEntry<HistoricalPriceListResponse>> historyCache = new ConcurrentHashMap<>();

    public StockDataService(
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

    public StockQuoteResponse getLatestQuote(String symbol) {
        String cleanSymbol = validateSymbol(symbol);

        StockQuoteResponse cachedQuote = getCachedValue(quoteCache, cleanSymbol);
        if (cachedQuote != null) {
            return cachedQuote;
        }

        if (demoMode) {
            StockQuoteResponse demoQuote = createDemoQuote(cleanSymbol);
            quoteCache.put(cleanSymbol, new CacheEntry<>(demoQuote, Instant.now()));
            return demoQuote;
        }

        validateApiSettings();

        JsonNode response = fetchAlphaVantageQuote(cleanSymbol);
        checkForApiErrors(response);

        JsonNode quote = response.path("Global Quote");
        if (quote.isMissingNode() || quote.isEmpty()) {
            throw new StockDataException(
                    "No stock quote data was found for symbol: " + cleanSymbol,
                    HttpStatus.NOT_FOUND
            );
        }

        StockQuoteResponse quoteResponse = mapToStockQuoteResponse(quote);
        quoteCache.put(cleanSymbol, new CacheEntry<>(quoteResponse, Instant.now()));

        return quoteResponse;
    }

    public HistoricalPriceListResponse getHistoricalPrices(String symbol, int days) {
        String cleanSymbol = validateSymbol(symbol);
        int safeDays = validateHistoryDays(days);
        String cacheKey = cleanSymbol + ":" + safeDays;

        HistoricalPriceListResponse cachedHistory = getCachedValue(historyCache, cacheKey);
        if (cachedHistory != null) {
            return cachedHistory;
        }

        if (demoMode) {
            HistoricalPriceListResponse demoHistory = createDemoHistory(cleanSymbol, safeDays);
            historyCache.put(cacheKey, new CacheEntry<>(demoHistory, Instant.now()));
            return demoHistory;
        }

        validateApiSettings();

        JsonNode response = fetchAlphaVantageDailySeries(cleanSymbol, safeDays);
        checkForApiErrors(response);

        JsonNode timeSeries = response.path("Time Series (Daily)");
        if (timeSeries.isMissingNode() || timeSeries.isEmpty()) {
            throw new StockDataException(
                    "No historical price data was found for symbol: " + cleanSymbol,
                    HttpStatus.NOT_FOUND
            );
        }

        List<HistoricalPriceResponse> prices = mapToHistoricalPrices(cleanSymbol, timeSeries);
        if (prices.isEmpty()) {
            throw new StockDataException(
                    "The stock API returned empty historical price data for symbol: " + cleanSymbol,
                    HttpStatus.NOT_FOUND
            );
        }

        prices.sort(Comparator.comparing(HistoricalPriceResponse::getDate));
        if (prices.size() > safeDays) {
            prices = new ArrayList<>(prices.subList(prices.size() - safeDays, prices.size()));
        }

        HistoricalPriceListResponse historyResponse = new HistoricalPriceListResponse(
                cleanSymbol,
                apiProvider.toLowerCase(),
                prices
        );
        historyCache.put(cacheKey, new CacheEntry<>(historyResponse, Instant.now()));

        return historyResponse;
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

    private int validateHistoryDays(int days) {
        if (days < 1) {
            throw new StockDataException(
                    "The days parameter must be at least 1.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (days > MAX_HISTORY_DAYS) {
            return MAX_HISTORY_DAYS;
        }

        return days;
    }

    private void validateApiSettings() {
        if (!"alphavantage".equalsIgnoreCase(apiProvider)) {
            throw new StockDataException(
                    "Unsupported stock API provider: " + apiProvider,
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

    private JsonNode fetchAlphaVantageQuote(String symbol) {
        String url = UriComponentsBuilder
                .fromHttpUrl(ALPHA_VANTAGE_URL)
                .queryParam("function", "GLOBAL_QUOTE")
                .queryParam("symbol", symbol)
                .queryParam("apikey", apiKey)
                .toUriString();

        try {
            JsonNode response = restTemplate.getForObject(url, JsonNode.class);
            if (response == null || response.isEmpty()) {
                throw new StockDataException(
                        "The stock API returned an empty response.",
                        HttpStatus.BAD_GATEWAY
                );
            }
            return response;
        } catch (RestClientException exception) {
            throw new StockDataException(
                    "Unable to connect to the stock API. Please try again later.",
                    HttpStatus.BAD_GATEWAY
            );
        }
    }

    private JsonNode fetchAlphaVantageDailySeries(String symbol, int days) {
        String outputSize = days > DEFAULT_HISTORY_DAYS ? "full" : "compact";
        String url = UriComponentsBuilder
                .fromHttpUrl(ALPHA_VANTAGE_URL)
                .queryParam("function", "TIME_SERIES_DAILY")
                .queryParam("symbol", symbol)
                .queryParam("outputsize", outputSize)
                .queryParam("apikey", apiKey)
                .toUriString();

        try {
            JsonNode response = restTemplate.getForObject(url, JsonNode.class);
            if (response == null || response.isEmpty()) {
                throw new StockDataException(
                        "The stock API returned an empty response.",
                        HttpStatus.BAD_GATEWAY
                );
            }
            return response;
        } catch (RestClientException exception) {
            throw new StockDataException(
                    "Unable to connect to the stock API. Please try again later.",
                    HttpStatus.BAD_GATEWAY
            );
        }
    }

    private void checkForApiErrors(JsonNode response) {
        if (response.has("Error Message")) {
            throw new StockDataException(
                    "Invalid stock symbol or API request. Please check the symbol and try again.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (response.has("Note")) {
            throw new StockDataException(
                    "API limit reached. Please wait and try again later, or use cached/demo data.",
                    HttpStatus.TOO_MANY_REQUESTS
            );
        }

        if (response.has("Information")) {
            String message = response.path("Information").asText("");
            if (message.toLowerCase().contains("rate limit")
                    || message.toLowerCase().contains("api rate")
                    || message.toLowerCase().contains("requests per day")) {
                throw new StockDataException(
                        "API limit reached. Please wait and try again later, or use cached/demo data.",
                        HttpStatus.TOO_MANY_REQUESTS
                );
            }

            throw new StockDataException(
                    message.isBlank() ? "The stock API returned an informational response." : message,
                    HttpStatus.TOO_MANY_REQUESTS
            );
        }
    }

    private StockQuoteResponse mapToStockQuoteResponse(JsonNode quote) {
        String symbol = requiredText(quote, "01. symbol");

        return new StockQuoteResponse(
                symbol,
                requiredDecimal(quote, "05. price"),
                requiredDecimal(quote, "02. open"),
                requiredDecimal(quote, "03. high"),
                requiredDecimal(quote, "04. low"),
                requiredDecimal(quote, "08. previous close"),
                requiredLong(quote, "06. volume"),
                requiredDecimal(quote, "09. change"),
                requiredDecimal(quote, "10. change percent"),
                requiredText(quote, "07. latest trading day"),
                apiProvider.toLowerCase()
        );
    }

    private List<HistoricalPriceResponse> mapToHistoricalPrices(String symbol, JsonNode timeSeries) {
        List<HistoricalPriceResponse> prices = new ArrayList<>();
        Iterator<Map.Entry<String, JsonNode>> fields = timeSeries.fields();

        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();
            String date = entry.getKey();
            JsonNode dailyData = entry.getValue();

            prices.add(new HistoricalPriceResponse(
                    symbol,
                    date,
                    requiredDecimal(dailyData, "1. open"),
                    requiredDecimal(dailyData, "2. high"),
                    requiredDecimal(dailyData, "3. low"),
                    requiredDecimal(dailyData, "4. close"),
                    requiredLong(dailyData, "5. volume")
            ));
        }

        return prices;
    }

    private <T> T getCachedValue(Map<String, CacheEntry<T>> cache, String key) {
        CacheEntry<T> entry = cache.get(key);
        if (entry == null) {
            return null;
        }

        if (Duration.between(entry.createdAt(), Instant.now()).compareTo(CACHE_DURATION) > 0) {
            cache.remove(key);
            return null;
        }

        return entry.value();
    }

    private StockQuoteResponse createDemoQuote(String symbol) {
        HistoricalPriceListResponse history = createDemoHistory(symbol, DEFAULT_HISTORY_DAYS);
        List<HistoricalPriceResponse> prices = history.getPrices();
        HistoricalPriceResponse latestPrice = prices.get(prices.size() - 1);
        HistoricalPriceResponse previousPrice = prices.get(prices.size() - 2);
        BigDecimal dailyChange = latestPrice.getClosePrice().subtract(previousPrice.getClosePrice());
        BigDecimal dailyChangePercent = dailyChange
                .divide(previousPrice.getClosePrice(), 8, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(4, RoundingMode.HALF_UP);

        return new StockQuoteResponse(
                symbol,
                latestPrice.getClosePrice(),
                latestPrice.getOpenPrice(),
                latestPrice.getHighPrice(),
                latestPrice.getLowPrice(),
                previousPrice.getClosePrice(),
                latestPrice.getVolume(),
                dailyChange.setScale(4, RoundingMode.HALF_UP),
                dailyChangePercent,
                latestPrice.getDate(),
                "demo"
        );
    }

    private HistoricalPriceListResponse createDemoHistory(String symbol, int days) {
        List<LocalDate> tradingDates = new ArrayList<>();
        List<HistoricalPriceResponse> prices = new ArrayList<>();
        LocalDate date = LocalDate.now();
        BigDecimal basePrice = DEMO_BASE_PRICES.getOrDefault(symbol, BigDecimal.valueOf(170));
        double symbolSeed = Math.abs(symbol.hashCode() % 11);
        double trendStep = 0.05 + (symbolSeed * 0.025);
        double waveSize = 1.2 + (symbolSeed * 0.18);
        BigDecimal previousClose = basePrice;

        while (tradingDates.size() < MAX_HISTORY_DAYS) {
            date = date.minusDays(1);
            if (date.getDayOfWeek().getValue() >= 6) {
                continue;
            }
            tradingDates.add(0, date);
        }

        for (int index = 0; index < tradingDates.size(); index++) {
            BigDecimal trend = BigDecimal.valueOf(index).multiply(BigDecimal.valueOf(trendStep));
            BigDecimal wave = BigDecimal.valueOf(Math.sin((index + symbolSeed) / 5.0) * waveSize);
            BigDecimal close = basePrice.add(trend).add(wave).setScale(4, RoundingMode.HALF_UP);
            BigDecimal open = previousClose.add(BigDecimal.valueOf(Math.cos((index + symbolSeed) / 4.0) * 1.3)).setScale(4, RoundingMode.HALF_UP);
            BigDecimal high = open.max(close).add(BigDecimal.valueOf(1.75 + (symbolSeed * 0.05))).setScale(4, RoundingMode.HALF_UP);
            BigDecimal low = open.min(close).subtract(BigDecimal.valueOf(1.55 + (symbolSeed * 0.04))).setScale(4, RoundingMode.HALF_UP);
            long volume = 20_000_000L + Math.abs(symbol.hashCode() % 25_000_000L) + (index * 37_000L) % 18_000_000L;

            prices.add(new HistoricalPriceResponse(
                    symbol,
                    tradingDates.get(index).toString(),
                    open,
                    high,
                    low,
                    close,
                    volume
            ));
            previousClose = close;
        }

        List<HistoricalPriceResponse> requestedPrices = prices.subList(prices.size() - days, prices.size());
        return new HistoricalPriceListResponse(symbol, "demo", new ArrayList<>(requestedPrices));
    }

    private String requiredText(JsonNode node, String fieldName) {
        String value = node.path(fieldName).asText();
        if (value == null || value.isBlank()) {
            throw new StockDataException(
                    "The stock API response is missing required field: " + fieldName,
                    HttpStatus.BAD_GATEWAY
            );
        }
        return value;
    }

    private BigDecimal requiredDecimal(JsonNode node, String fieldName) {
        String value = requiredText(node, fieldName).replace("%", "");
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException exception) {
            throw new StockDataException(
                    "The stock API returned an invalid number for field: " + fieldName,
                    HttpStatus.BAD_GATEWAY
            );
        }
    }

    private Long requiredLong(JsonNode node, String fieldName) {
        String value = requiredText(node, fieldName);
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException exception) {
            throw new StockDataException(
                    "The stock API returned an invalid whole number for field: " + fieldName,
                    HttpStatus.BAD_GATEWAY
            );
        }
    }

    private record CacheEntry<T>(T value, Instant createdAt) {
    }
}
