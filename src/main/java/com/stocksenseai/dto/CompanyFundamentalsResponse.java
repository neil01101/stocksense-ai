package com.stocksenseai.dto;

import java.math.BigDecimal;

public class CompanyFundamentalsResponse {

    private String symbol;
    private String companyName;
    private String description;
    private String exchange;
    private String currency;
    private String country;
    private String sector;
    private String industry;
    private BigDecimal marketCapitalization;
    private BigDecimal peRatio;
    private BigDecimal pegRatio;
    private BigDecimal bookValue;
    private BigDecimal dividendPerShare;
    private BigDecimal dividendYield;
    private BigDecimal eps;
    private BigDecimal revenuePerShareTTM;
    private BigDecimal profitMargin;
    private BigDecimal operatingMarginTTM;
    private BigDecimal returnOnAssetsTTM;
    private BigDecimal returnOnEquityTTM;
    private BigDecimal revenueTTM;
    private BigDecimal grossProfitTTM;
    private BigDecimal quarterlyEarningsGrowthYOY;
    private BigDecimal quarterlyRevenueGrowthYOY;
    private BigDecimal analystTargetPrice;
    private BigDecimal trailingPE;
    private BigDecimal forwardPE;
    private BigDecimal priceToSalesRatioTTM;
    private BigDecimal priceToBookRatio;
    private BigDecimal evToRevenue;
    private BigDecimal evToEbitda;
    private BigDecimal beta;
    private BigDecimal fiftyTwoWeekHigh;
    private BigDecimal fiftyTwoWeekLow;
    private BigDecimal movingAverage50Day;
    private BigDecimal movingAverage200Day;
    private BigDecimal sharesOutstanding;
    private String provider;
    private String disclaimer;

    public CompanyFundamentalsResponse(
            String symbol,
            String companyName,
            String description,
            String exchange,
            String currency,
            String country,
            String sector,
            String industry,
            BigDecimal marketCapitalization,
            BigDecimal peRatio,
            BigDecimal pegRatio,
            BigDecimal bookValue,
            BigDecimal dividendPerShare,
            BigDecimal dividendYield,
            BigDecimal eps,
            BigDecimal revenuePerShareTTM,
            BigDecimal profitMargin,
            BigDecimal operatingMarginTTM,
            BigDecimal returnOnAssetsTTM,
            BigDecimal returnOnEquityTTM,
            BigDecimal revenueTTM,
            BigDecimal grossProfitTTM,
            BigDecimal quarterlyEarningsGrowthYOY,
            BigDecimal quarterlyRevenueGrowthYOY,
            BigDecimal analystTargetPrice,
            BigDecimal trailingPE,
            BigDecimal forwardPE,
            BigDecimal priceToSalesRatioTTM,
            BigDecimal priceToBookRatio,
            BigDecimal evToRevenue,
            BigDecimal evToEbitda,
            BigDecimal beta,
            BigDecimal fiftyTwoWeekHigh,
            BigDecimal fiftyTwoWeekLow,
            BigDecimal movingAverage50Day,
            BigDecimal movingAverage200Day,
            BigDecimal sharesOutstanding,
            String provider,
            String disclaimer
    ) {
        this.symbol = symbol;
        this.companyName = companyName;
        this.description = description;
        this.exchange = exchange;
        this.currency = currency;
        this.country = country;
        this.sector = sector;
        this.industry = industry;
        this.marketCapitalization = marketCapitalization;
        this.peRatio = peRatio;
        this.pegRatio = pegRatio;
        this.bookValue = bookValue;
        this.dividendPerShare = dividendPerShare;
        this.dividendYield = dividendYield;
        this.eps = eps;
        this.revenuePerShareTTM = revenuePerShareTTM;
        this.profitMargin = profitMargin;
        this.operatingMarginTTM = operatingMarginTTM;
        this.returnOnAssetsTTM = returnOnAssetsTTM;
        this.returnOnEquityTTM = returnOnEquityTTM;
        this.revenueTTM = revenueTTM;
        this.grossProfitTTM = grossProfitTTM;
        this.quarterlyEarningsGrowthYOY = quarterlyEarningsGrowthYOY;
        this.quarterlyRevenueGrowthYOY = quarterlyRevenueGrowthYOY;
        this.analystTargetPrice = analystTargetPrice;
        this.trailingPE = trailingPE;
        this.forwardPE = forwardPE;
        this.priceToSalesRatioTTM = priceToSalesRatioTTM;
        this.priceToBookRatio = priceToBookRatio;
        this.evToRevenue = evToRevenue;
        this.evToEbitda = evToEbitda;
        this.beta = beta;
        this.fiftyTwoWeekHigh = fiftyTwoWeekHigh;
        this.fiftyTwoWeekLow = fiftyTwoWeekLow;
        this.movingAverage50Day = movingAverage50Day;
        this.movingAverage200Day = movingAverage200Day;
        this.sharesOutstanding = sharesOutstanding;
        this.provider = provider;
        this.disclaimer = disclaimer;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getDescription() {
        return description;
    }

    public String getExchange() {
        return exchange;
    }

    public String getCurrency() {
        return currency;
    }

    public String getCountry() {
        return country;
    }

    public String getSector() {
        return sector;
    }

    public String getIndustry() {
        return industry;
    }

    public BigDecimal getMarketCapitalization() {
        return marketCapitalization;
    }

    public BigDecimal getPeRatio() {
        return peRatio;
    }

    public BigDecimal getPegRatio() {
        return pegRatio;
    }

    public BigDecimal getBookValue() {
        return bookValue;
    }

    public BigDecimal getDividendPerShare() {
        return dividendPerShare;
    }

    public BigDecimal getDividendYield() {
        return dividendYield;
    }

    public BigDecimal getEps() {
        return eps;
    }

    public BigDecimal getRevenuePerShareTTM() {
        return revenuePerShareTTM;
    }

    public BigDecimal getProfitMargin() {
        return profitMargin;
    }

    public BigDecimal getOperatingMarginTTM() {
        return operatingMarginTTM;
    }

    public BigDecimal getReturnOnAssetsTTM() {
        return returnOnAssetsTTM;
    }

    public BigDecimal getReturnOnEquityTTM() {
        return returnOnEquityTTM;
    }

    public BigDecimal getRevenueTTM() {
        return revenueTTM;
    }

    public BigDecimal getGrossProfitTTM() {
        return grossProfitTTM;
    }

    public BigDecimal getQuarterlyEarningsGrowthYOY() {
        return quarterlyEarningsGrowthYOY;
    }

    public BigDecimal getQuarterlyRevenueGrowthYOY() {
        return quarterlyRevenueGrowthYOY;
    }

    public BigDecimal getAnalystTargetPrice() {
        return analystTargetPrice;
    }

    public BigDecimal getTrailingPE() {
        return trailingPE;
    }

    public BigDecimal getForwardPE() {
        return forwardPE;
    }

    public BigDecimal getPriceToSalesRatioTTM() {
        return priceToSalesRatioTTM;
    }

    public BigDecimal getPriceToBookRatio() {
        return priceToBookRatio;
    }

    public BigDecimal getEvToRevenue() {
        return evToRevenue;
    }

    public BigDecimal getEvToEbitda() {
        return evToEbitda;
    }

    public BigDecimal getBeta() {
        return beta;
    }

    public BigDecimal getFiftyTwoWeekHigh() {
        return fiftyTwoWeekHigh;
    }

    public BigDecimal getFiftyTwoWeekLow() {
        return fiftyTwoWeekLow;
    }

    public BigDecimal getMovingAverage50Day() {
        return movingAverage50Day;
    }

    public BigDecimal getMovingAverage200Day() {
        return movingAverage200Day;
    }

    public BigDecimal getSharesOutstanding() {
        return sharesOutstanding;
    }

    public String getProvider() {
        return provider;
    }

    public String getDisclaimer() {
        return disclaimer;
    }
}
