package com.stocksenseai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.stocksenseai.dto.CompanyFundamentalsResponse;
import com.stocksenseai.exception.StockDataException;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class CompanyFundamentalsService {

    private static final String ALPHA_VANTAGE_URL = "https://www.alphavantage.co/query";
    private static final String API_KEY_PLACEHOLDER = "YOUR_API_KEY_HERE";
    private static final String DISCLAIMER = "This is educational analysis only and not financial advice.";
    private static final Duration CACHE_DURATION = Duration.ofHours(24);

    private final RestTemplate restTemplate;
    private final String apiKey;
    private final String apiProvider;
    private final boolean demoMode;
    private final Map<String, CacheEntry<CompanyFundamentalsResponse>> fundamentalsCache = new ConcurrentHashMap<>();

    public CompanyFundamentalsService(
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

    public CompanyFundamentalsResponse getCompanyFundamentals(String symbol) {
        String cleanSymbol = validateSymbol(symbol);
        CompanyFundamentalsResponse cachedResponse = getCachedValue(cleanSymbol);
        if (cachedResponse != null) {
            return cachedResponse;
        }

        CompanyFundamentalsResponse response;
        if (demoMode) {
            response = createDemoFundamentals(cleanSymbol);
        } else {
            validateApiSettings();
            JsonNode apiResponse = fetchAlphaVantageOverview(cleanSymbol);
            checkForApiErrors(apiResponse);
            response = mapToFundamentals(cleanSymbol, apiResponse);
        }

        fundamentalsCache.put(cleanSymbol, new CacheEntry<>(response, Instant.now()));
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

    private JsonNode fetchAlphaVantageOverview(String symbol) {
        String url = UriComponentsBuilder
                .fromHttpUrl(ALPHA_VANTAGE_URL)
                .queryParam("function", "OVERVIEW")
                .queryParam("symbol", symbol)
                .queryParam("apikey", apiKey)
                .toUriString();

        try {
            JsonNode response = restTemplate.getForObject(url, JsonNode.class);
            if (response == null || response.isEmpty()) {
                throw new StockDataException("Company fundamentals are unavailable for this symbol.", HttpStatus.NOT_FOUND);
            }
            return response;
        } catch (RestClientException exception) {
            throw new StockDataException(
                    "Unable to connect to the company fundamentals provider. Please try again later.",
                    HttpStatus.BAD_GATEWAY
            );
        }
    }

    private void checkForApiErrors(JsonNode response) {
        if (response.has("Error Message")) {
            throw new StockDataException(
                    "Invalid stock symbol or fundamentals request. Please check the symbol and try again.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (response.has("Note")) {
            throw new StockDataException(
                    "Stock data provider limit reached. Try again later or enable demo mode.",
                    HttpStatus.TOO_MANY_REQUESTS
            );
        }

        if (response.has("Information")) {
            String message = response.path("Information").asText("");
            if (message.toLowerCase().contains("rate limit")
                    || message.toLowerCase().contains("api rate")
                    || message.toLowerCase().contains("requests per day")) {
                throw new StockDataException(
                        "Stock data provider limit reached. Try again later or enable demo mode.",
                        HttpStatus.TOO_MANY_REQUESTS
                );
            }

            throw new StockDataException(
                    message.isBlank() ? "The fundamentals provider returned an informational response." : message,
                    HttpStatus.BAD_GATEWAY
            );
        }
    }

    private CompanyFundamentalsResponse mapToFundamentals(String symbol, JsonNode overview) {
        String responseSymbol = cleanText(overview.path("Symbol").asText(""));
        String companyName = cleanText(overview.path("Name").asText(""));

        if (responseSymbol == null && companyName == null) {
            throw new StockDataException("Company fundamentals are unavailable for this symbol.", HttpStatus.NOT_FOUND);
        }

        return new CompanyFundamentalsResponse(
                responseSymbol == null ? symbol : responseSymbol,
                companyName,
                cleanText(overview.path("Description").asText("")),
                cleanText(overview.path("Exchange").asText("")),
                cleanText(overview.path("Currency").asText("")),
                cleanText(overview.path("Country").asText("")),
                cleanText(overview.path("Sector").asText("")),
                cleanText(overview.path("Industry").asText("")),
                cleanDecimal(overview.path("MarketCapitalization").asText("")),
                cleanDecimal(overview.path("PERatio").asText("")),
                cleanDecimal(overview.path("PEGRatio").asText("")),
                cleanDecimal(overview.path("BookValue").asText("")),
                cleanDecimal(overview.path("DividendPerShare").asText("")),
                cleanDecimal(overview.path("DividendYield").asText("")),
                cleanDecimal(overview.path("EPS").asText("")),
                cleanDecimal(overview.path("RevenuePerShareTTM").asText("")),
                cleanDecimal(overview.path("ProfitMargin").asText("")),
                cleanDecimal(overview.path("OperatingMarginTTM").asText("")),
                cleanDecimal(overview.path("ReturnOnAssetsTTM").asText("")),
                cleanDecimal(overview.path("ReturnOnEquityTTM").asText("")),
                cleanDecimal(overview.path("RevenueTTM").asText("")),
                cleanDecimal(overview.path("GrossProfitTTM").asText("")),
                cleanDecimal(overview.path("QuarterlyEarningsGrowthYOY").asText("")),
                cleanDecimal(overview.path("QuarterlyRevenueGrowthYOY").asText("")),
                cleanDecimal(overview.path("AnalystTargetPrice").asText("")),
                cleanDecimal(overview.path("TrailingPE").asText("")),
                cleanDecimal(overview.path("ForwardPE").asText("")),
                cleanDecimal(overview.path("PriceToSalesRatioTTM").asText("")),
                cleanDecimal(overview.path("PriceToBookRatio").asText("")),
                cleanDecimal(overview.path("EVToRevenue").asText("")),
                cleanDecimal(overview.path("EVToEBITDA").asText("")),
                cleanDecimal(overview.path("Beta").asText("")),
                cleanDecimal(overview.path("52WeekHigh").asText("")),
                cleanDecimal(overview.path("52WeekLow").asText("")),
                cleanDecimal(overview.path("50DayMovingAverage").asText("")),
                cleanDecimal(overview.path("200DayMovingAverage").asText("")),
                cleanDecimal(overview.path("SharesOutstanding").asText("")),
                apiProvider.toLowerCase(),
                DISCLAIMER
        );
    }

    private CompanyFundamentalsResponse createDemoFundamentals(String symbol) {
        DemoCompany company = demoCompany(symbol);

        return new CompanyFundamentalsResponse(
                symbol,
                company.name(),
                company.description(),
                "NASDAQ",
                "USD",
                "USA",
                company.sector(),
                company.industry(),
                company.marketCap(),
                BigDecimal.valueOf(28.4),
                BigDecimal.valueOf(2.1),
                BigDecimal.valueOf(18.6),
                BigDecimal.valueOf(0.96),
                BigDecimal.valueOf(0.0058),
                BigDecimal.valueOf(6.42),
                BigDecimal.valueOf(25.8),
                BigDecimal.valueOf(0.245),
                BigDecimal.valueOf(0.302),
                BigDecimal.valueOf(0.181),
                BigDecimal.valueOf(1.124),
                company.revenue(),
                company.grossProfit(),
                BigDecimal.valueOf(0.083),
                BigDecimal.valueOf(0.061),
                company.targetPrice(),
                BigDecimal.valueOf(29.1),
                BigDecimal.valueOf(25.7),
                BigDecimal.valueOf(7.4),
                BigDecimal.valueOf(38.6),
                BigDecimal.valueOf(7.8),
                BigDecimal.valueOf(21.5),
                BigDecimal.valueOf(1.18),
                company.high52(),
                company.low52(),
                company.ma50(),
                company.ma200(),
                company.shares(),
                "demo",
                DISCLAIMER
        );
    }

    private DemoCompany demoCompany(String symbol) {
        return switch (symbol) {
            case "MSFT" -> new DemoCompany(
                    "Microsoft Corporation",
                    "Microsoft develops software, cloud services, devices, and business solutions.",
                    "Technology",
                    "Software Infrastructure",
                    BigDecimal.valueOf(3_150_000_000_000L),
                    BigDecimal.valueOf(245_000_000_000L),
                    BigDecimal.valueOf(171_000_000_000L),
                    BigDecimal.valueOf(455),
                    BigDecimal.valueOf(468),
                    BigDecimal.valueOf(350),
                    BigDecimal.valueOf(420),
                    BigDecimal.valueOf(390),
                    BigDecimal.valueOf(7_430_000_000L)
            );
            case "TSLA" -> new DemoCompany(
                    "Tesla Inc.",
                    "Tesla designs electric vehicles, energy generation systems, and energy storage products.",
                    "Consumer Cyclical",
                    "Auto Manufacturers",
                    BigDecimal.valueOf(780_000_000_000L),
                    BigDecimal.valueOf(104_000_000_000L),
                    BigDecimal.valueOf(18_000_000_000L),
                    BigDecimal.valueOf(285),
                    BigDecimal.valueOf(299),
                    BigDecimal.valueOf(138),
                    BigDecimal.valueOf(245),
                    BigDecimal.valueOf(222),
                    BigDecimal.valueOf(3_190_000_000L)
            );
            case "NVDA" -> new DemoCompany(
                    "NVIDIA Corporation",
                    "NVIDIA designs graphics processors, accelerated computing platforms, and AI infrastructure products.",
                    "Technology",
                    "Semiconductors",
                    BigDecimal.valueOf(2_900_000_000_000L),
                    BigDecimal.valueOf(130_000_000_000L),
                    BigDecimal.valueOf(98_000_000_000L),
                    BigDecimal.valueOf(125),
                    BigDecimal.valueOf(132),
                    BigDecimal.valueOf(77),
                    BigDecimal.valueOf(114),
                    BigDecimal.valueOf(102),
                    BigDecimal.valueOf(24_600_000_000L)
            );
            case "AMZN" -> new DemoCompany(
                    "Amazon.com Inc.",
                    "Amazon operates online retail, cloud computing, advertising, logistics, and digital entertainment businesses.",
                    "Consumer Cyclical",
                    "Internet Retail",
                    BigDecimal.valueOf(1_950_000_000_000L),
                    BigDecimal.valueOf(620_000_000_000L),
                    BigDecimal.valueOf(290_000_000_000L),
                    BigDecimal.valueOf(235),
                    BigDecimal.valueOf(242),
                    BigDecimal.valueOf(151),
                    BigDecimal.valueOf(188),
                    BigDecimal.valueOf(176),
                    BigDecimal.valueOf(10_500_000_000L)
            );
            case "GOOGL" -> new DemoCompany(
                    "Alphabet Inc.",
                    "Alphabet provides search, advertising, cloud, video, mobile software, and AI-related services.",
                    "Communication Services",
                    "Internet Content & Information",
                    BigDecimal.valueOf(2_100_000_000_000L),
                    BigDecimal.valueOf(350_000_000_000L),
                    BigDecimal.valueOf(210_000_000_000L),
                    BigDecimal.valueOf(205),
                    BigDecimal.valueOf(212),
                    BigDecimal.valueOf(135),
                    BigDecimal.valueOf(174),
                    BigDecimal.valueOf(165),
                    BigDecimal.valueOf(12_400_000_000L)
            );
            case "META" -> new DemoCompany(
                    "Meta Platforms Inc.",
                    "Meta operates social media, messaging, advertising, and virtual reality platforms.",
                    "Communication Services",
                    "Internet Content & Information",
                    BigDecimal.valueOf(1_250_000_000_000L),
                    BigDecimal.valueOf(150_000_000_000L),
                    BigDecimal.valueOf(120_000_000_000L),
                    BigDecimal.valueOf(590),
                    BigDecimal.valueOf(610),
                    BigDecimal.valueOf(410),
                    BigDecimal.valueOf(515),
                    BigDecimal.valueOf(485),
                    BigDecimal.valueOf(2_550_000_000L)
            );
            default -> new DemoCompany(
                    "Apple Inc.",
                    "Apple designs smartphones, computers, tablets, wearables, services, and related consumer technology products.",
                    "Technology",
                    "Consumer Electronics",
                    BigDecimal.valueOf(3_200_000_000_000L),
                    BigDecimal.valueOf(395_000_000_000L),
                    BigDecimal.valueOf(180_000_000_000L),
                    BigDecimal.valueOf(230),
                    BigDecimal.valueOf(237),
                    BigDecimal.valueOf(164),
                    BigDecimal.valueOf(198),
                    BigDecimal.valueOf(187),
                    BigDecimal.valueOf(15_400_000_000L)
            );
        };
    }

    private String cleanText(String value) {
        if (value == null) {
            return null;
        }
        String cleanValue = value.trim();
        if (cleanValue.isEmpty()
                || "None".equalsIgnoreCase(cleanValue)
                || "null".equalsIgnoreCase(cleanValue)
                || "-".equals(cleanValue)) {
            return null;
        }
        return cleanValue;
    }

    private BigDecimal cleanDecimal(String value) {
        String cleanValue = cleanText(value);
        if (cleanValue == null) {
            return null;
        }

        try {
            return new BigDecimal(cleanValue.replace(",", "").replace("%", ""));
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private CompanyFundamentalsResponse getCachedValue(String symbol) {
        CacheEntry<CompanyFundamentalsResponse> entry = fundamentalsCache.get(symbol);
        if (entry == null) {
            return null;
        }

        if (Duration.between(entry.createdAt(), Instant.now()).compareTo(CACHE_DURATION) > 0) {
            fundamentalsCache.remove(symbol);
            return null;
        }

        return entry.value();
    }

    private record CacheEntry<T>(T value, Instant createdAt) {
    }

    private record DemoCompany(
            String name,
            String description,
            String sector,
            String industry,
            BigDecimal marketCap,
            BigDecimal revenue,
            BigDecimal grossProfit,
            BigDecimal targetPrice,
            BigDecimal high52,
            BigDecimal low52,
            BigDecimal ma50,
            BigDecimal ma200,
            BigDecimal shares
    ) {
    }
}
