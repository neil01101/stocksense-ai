# StockSense AI

StockSense AI is a stock market analysis web application that will help users enter a stock symbol, fetch market data, analyze short-term movement, and eventually generate signals such as BUY, HOLD, SELL, or WARNING.

This project currently includes the backend foundation, latest and historical stock data, technical analysis calculations, educational BUY/HOLD/SELL/WARNING signal generation, login, user-specific watchlist, user-specific recommendations, user-specific portfolio tracking, and a polished React dashboard. It does not include deployment yet.

## Technologies Used

- Java 17
- Spring Boot
- Maven
- REST API
- Spring Data JPA
- H2 file-based database

## Folder Structure

```text
src/main/java/com/stocksenseai
+-- config
+-- controller
+-- dto
+-- exception
+-- model
+-- repository
+-- service
+-- StockSenseAiApplication.java
```

### Folder Purpose

- `controller`: Handles REST API requests and responses.
- `service`: Will contain business logic in future steps.
- `model`: Will contain application data models in future steps.
- `dto`: Contains DTOs used to send clean API responses.
- `repository`: Will contain database access code in future steps.
- `config`: Will contain application configuration classes in future steps.
- `exception`: Will contain custom exception handling in future steps.

## API Key Setup

This project uses Alpha Vantage for latest stock quote data and historical daily price data.

Open `src/main/resources/application.properties` and replace the placeholder value:

```properties
stock.api.provider=alphavantage
stock.api.key=YOUR_API_KEY_HERE
stock.api.demo-mode=false
```

Example:

```properties
stock.api.provider=alphavantage
stock.api.key=your_real_alpha_vantage_api_key
stock.api.demo-mode=false
```

Do not put the API key directly inside Java files.

## Database Setup

The watchlist uses an H2 file-based database for now. This keeps setup beginner-friendly and does not require installing MySQL.

Database files are stored under:

```text
./data/stocksense
```

The main database settings are in `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:h2:file:./data/stocksense
spring.datasource.driverClassName=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=update
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
```

### H2 Console

Start the backend, then open:

```text
http://localhost:8080/h2-console
```

Use:

```text
JDBC URL: jdbc:h2:file:./data/stocksense
Username: sa
Password: leave blank
```

## Alpha Vantage Limit, Caching, and Demo Mode

Alpha Vantage free API keys have a small daily request limit. If you refresh the same endpoint many times, the limit can be reached quickly.

To reduce API usage, this backend uses simple in-memory caching:

- Latest quote data is cached by stock symbol.
- Historical price data is cached by stock symbol and requested `days`.
- Cached data is reused for 15 minutes.
- The analysis endpoint uses historical data only, so it does not make a separate latest quote API call.

Because this cache is in memory, it resets when the Spring Boot application restarts.

### Demo Mode

If you hit the API limit or want to test without calling Alpha Vantage, enable demo mode:

```properties
stock.api.demo-mode=true
```

When demo mode is enabled, the backend returns sample historical stock data from code. This lets you test the history and analysis endpoints without using Alpha Vantage requests.

Set it back to `false` when you want real API data again:

```properties
stock.api.demo-mode=false
```

## Current APIs

### Health Check

```http
GET /api/health
```

Expected response:

```json
{
  "status": "UP",
  "app": "StockSense AI",
  "message": "Backend is running successfully"
}
```

### Latest Stock Quote

```http
GET /api/stocks/{symbol}
```

Example:

```text
http://localhost:8080/api/stocks/AAPL
```

Sample response:

```json
{
  "symbol": "AAPL",
  "currentPrice": 189.9800,
  "openPrice": 188.1500,
  "highPrice": 190.3200,
  "lowPrice": 187.5400,
  "previousClose": 188.5900,
  "volume": 45781234,
  "dailyChange": 1.3900,
  "dailyChangePercent": 0.7371,
  "lastUpdated": "2026-05-15",
  "provider": "alphavantage"
}
```

### Historical Daily Prices

```http
GET /api/stocks/{symbol}/history
```

Optional query parameter:

```text
days=100
```

If `days` is not provided, the backend returns up to 100 trading days. If `days` is greater than 500, the backend caps it at 500 for now.

Examples:

```text
http://localhost:8080/api/stocks/AAPL/history
http://localhost:8080/api/stocks/AAPL/history?days=50
http://localhost:8080/api/stocks/AAPL/history?days=100
```

Sample response:

```json
{
  "symbol": "AAPL",
  "provider": "alphavantage",
  "prices": [
    {
      "symbol": "AAPL",
      "date": "2026-05-12",
      "openPrice": 299.1200,
      "highPrice": 301.0000,
      "lowPrice": 297.2400,
      "closePrice": 298.8700,
      "volume": 42135000
    },
    {
      "symbol": "AAPL",
      "date": "2026-05-13",
      "openPrice": 299.8200,
      "highPrice": 300.4500,
      "lowPrice": 295.3800,
      "closePrice": 298.2100,
      "volume": 35324922
    }
  ]
}
```

### Stock Analysis

```http
GET /api/stocks/{symbol}/analysis
```

Optional query parameter:

```text
days=100
```

If `days` is not provided, the backend uses 100 trading days.

Example:

```text
http://localhost:8080/api/stocks/AAPL/analysis?days=100
```

Sample response:

```json
{
  "symbol": "AAPL",
  "currentPrice": 298.2100,
  "movingAverage20": 292.6245,
  "movingAverage50": 281.4478,
  "rsi": 58.7321,
  "volatilityPercent": 1.8425,
  "forecastPrice": 301.1921,
  "trendDirection": "UPWARD",
  "analysisSummary": "The stock is showing an upward trend based on recent closing prices. RSI is 58.7321 and recent volatility is 1.8425%.",
  "signal": "BUY",
  "riskLevel": "LOW",
  "signalExplanation": "The stock is trading above its 50-day moving average, the 20-day moving average is above the 50-day moving average, and the trend is upward.",
  "provider": "alphavantage",
  "disclaimer": "This is educational analysis only and not financial advice."
}
```

## What the Analysis Values Mean

- `movingAverage20`: The average closing price from the latest 20 trading days.
- `movingAverage50`: The average closing price from the latest 50 trading days.
- `rsi`: Relative Strength Index, a 0-100 momentum value based on recent gains and losses.
- `volatilityPercent`: The standard deviation of recent daily percentage returns, shown as a percentage.
- `forecastPrice`: A simple educational forecast based on whether recent average closing prices are higher or lower than older average closing prices.
- `trendDirection`: A basic direction label: `UPWARD`, `DOWNWARD`, or `SIDEWAYS`.
- `signal`: A simple educational signal: `BUY`, `HOLD`, `SELL`, or `WARNING`.
- `riskLevel`: A basic risk label: `LOW`, `MEDIUM`, or `HIGH`.

## What the Signals Mean

- `BUY`: The stock has several positive technical conditions, such as price above the 50-day moving average, 20-day moving average above the 50-day moving average, upward trend, acceptable RSI, and manageable volatility.
- `HOLD`: The stock has mixed or neutral indicators, a sideways trend, or not enough data for a strong signal.
- `SELL`: The stock has weaker technical conditions, such as price below the 50-day moving average, 20-day moving average below the 50-day moving average, downward trend, or forecast price below current price.
- `WARNING`: The stock may be risky because RSI is above 70, volatility is above 5%, price is far below the 50-day moving average, or the trend is downward while RSI is high.

## What the Risk Levels Mean

- `LOW`: RSI is generally neutral, volatility is below 2%, and the trend is stable or upward.
- `MEDIUM`: RSI is somewhat elevated, volatility is between 2% and 5%, or the trend is mixed/sideways.
- `HIGH`: RSI is above 70, volatility is above 5%, or the stock shows a strong downward trend.

All analysis and signal output is educational only and is not financial advice.

### Watchlist

The watchlist stores stock symbols in the H2 file-based database, so saved symbols remain after the backend restarts.

```http
GET /api/watchlist
POST /api/watchlist
DELETE /api/watchlist/{symbol}
GET /api/watchlist/analysis
```

Add request body:

```json
{
  "symbol": "AAPL"
}
```

Example response:

```json
{
  "symbols": ["AAPL", "MSFT"],
  "symbol": "AAPL",
  "message": "AAPL added to watchlist."
}
```

To test persistence:

1. Add a symbol such as `AAPL` from the frontend.
2. Stop the Spring Boot backend.
3. Start the backend again.
4. Refresh the frontend.
5. The saved symbol should still appear in the watchlist.

### Watchlist Recommendations

The recommendation endpoint analyzes every symbol currently saved in the watchlist:

```http
GET /api/watchlist/analysis
```

It returns a list sorted by `score` from highest to lowest. If one symbol cannot be analyzed because of an API limit, invalid data, or another stock API issue, that symbol includes an `error` field and the endpoint continues analyzing the remaining symbols.

Example response item:

```json
{
  "symbol": "AAPL",
  "currentPrice": 298.21,
  "movingAverage20": 280.0465,
  "movingAverage50": 265.3904,
  "rsi": 58.5125,
  "volatilityPercent": 1.4661,
  "forecastPrice": 304.1742,
  "trendDirection": "UPWARD",
  "signal": "BUY",
  "riskLevel": "LOW",
  "signalExplanation": "The stock is trading above its 50-day moving average, the 20-day moving average is above the 50-day moving average, and the trend is upward.",
  "score": 100,
  "provider": "alphavantage",
  "disclaimer": "This is educational analysis only and not financial advice.",
  "error": null
}
```

The score is a simple educational 0-100 value:

- BUY signals add points.
- HOLD signals receive a medium score.
- SELL and WARNING signals reduce the score.
- LOW risk increases the score.
- HIGH risk reduces the score.
- UPWARD trend increases the score.
- RSI between 40 and 70 increases the score.
- RSI above 70 or high volatility reduces the score.

This score is only an educational screener value and is not financial advice.

## Step 12: UI/UX Polish

The React frontend has been polished into a cleaner MVP dashboard experience.

UI improvements include:

- A clearer top header with the app name, subtitle, provider label, and educational disclaimer.
- A cleaner stock search area with symbol input, Analyze button, Add to Watchlist button, and user-friendly loading messages.
- Improved analysis cards for current price, moving averages, RSI, volatility, forecast price, trend direction, signal, and risk level.
- Professional signal and risk badges for `BUY`, `HOLD`, `SELL`, `WARNING`, `LOW`, `MEDIUM`, and `HIGH`.
- A historical closing price chart inside a clean dashboard card.
- A clearer watchlist section with Analyze and Remove actions for each saved stock.
- A Watchlist Recommendations section grouped into Best Candidates, Hold / Neutral, Sell / Caution, and High Risk Warnings.
- A "How to Read This Analysis" section that explains each indicator in beginner-friendly language.
- A "Signal Guide" section that explains what each signal means.
- A footer reminder that StockSense AI provides educational analysis only and is not financial advice.
- Responsive styling for desktop, tablet, and mobile widths.

To test the polished MVP, run the backend and frontend, then check:

- Search and analysis for symbols such as `AAPL`, `MSFT`, or `TSLA`.
- Historical closing price chart loading.
- Add, analyze, and remove watchlist symbols.
- Refresh Watchlist Recommendations.
- Empty watchlist message.
- Error messages when the backend is stopped or the stock provider limit is reached.

## Step 13: Login System

StockSense AI now includes a basic JWT login system. This is the authentication foundation only. The watchlist is not user-specific yet.

Backend authentication includes:

- `AppUser` entity stored in the H2 database.
- Unique user email addresses.
- BCrypt password encryption.
- JWT token generation after register or login.
- `/api/auth/me` lookup from the bearer token.
- Spring Security configuration that keeps stock analysis, watchlist, health check, and H2 console routes working as before.

Frontend authentication includes:

- Login form.
- Register form.
- Logout button.
- Logged-in user name and email display.
- JWT saved in browser `localStorage`.
- Automatic `/api/auth/me` check on page load when a token exists.

### Auth Endpoints

Register:

```http
POST /api/auth/register
```

Example body:

```json
{
  "name": "Test User",
  "email": "test@example.com",
  "password": "password123"
}
```

Login:

```http
POST /api/auth/login
```

Example body:

```json
{
  "email": "test@example.com",
  "password": "password123"
}
```

Current logged-in user:

```http
GET /api/auth/me
Authorization: Bearer YOUR_TOKEN_HERE
```

Register and login return a response like:

```json
{
  "token": "jwt-token-here",
  "user": {
    "id": 1,
    "name": "Test User",
    "email": "test@example.com",
    "createdAt": "2026-05-15T18:30:00"
  },
  "message": "Login successful"
}
```

The frontend stores the token in `localStorage` under:

```text
stocksenseAiToken
```

### How to Test Login

1. Start the backend.
2. Start the frontend.
3. Open `http://localhost:5173`.
4. Use the Register tab to create a new account.
5. Confirm the page shows the logged-in name and email.
6. Click Logout.
7. Use the Login tab with the same email and password.
8. Refresh the page and confirm the user stays logged in.
9. Confirm existing stock search, chart, watchlist, and recommendations still work.

## Step 14: User-Specific Watchlist

The watchlist is now linked to the logged-in user.

What changed:

- Each `WatchlistItem` belongs to one `AppUser`.
- The same user cannot add the same stock symbol twice.
- Different users can save the same symbol independently.
- Watchlist recommendations analyze only the logged-in user's saved symbols.
- Stock search, stock analysis, and historical charts remain public.
- Watchlist and recommendation endpoints now require a JWT token.

Protected watchlist endpoints:

```http
GET /api/watchlist
POST /api/watchlist
DELETE /api/watchlist/{symbol}
GET /api/watchlist/analysis
```

These requests must include:

```http
Authorization: Bearer YOUR_TOKEN_HERE
```

Public endpoints remain:

```http
POST /api/auth/register
POST /api/auth/login
GET /api/health
GET /api/stocks/**
GET /h2-console/**
```

### How to Test With Two Users

1. Register user A, for example `usera@example.com`.
2. Add `AAPL` and `MSFT` to user A's watchlist.
3. Logout.
4. Register or login as user B, for example `userb@example.com`.
5. Confirm user B's watchlist starts empty.
6. Add `AAPL` to user B's watchlist.
7. Confirm user B can save `AAPL` even though user A already saved it.
8. Logout and login as user A again.
9. Confirm user A still sees only `AAPL` and `MSFT`.
10. Refresh Watchlist Recommendations and confirm it only analyzes the current user's symbols.

### H2 Development Reset Note

Older development data may contain global watchlist rows from before login existed. The old H2 table may also still have a global unique constraint on `symbol`, which can prevent two different users from saving the same stock.

If you see database schema errors or if different users cannot both save `AAPL`, stop the backend and reset the local H2 database by deleting the project `data` folder:

```powershell
cd "C:\Users\Admin\OneDrive\Documents\Program"
Remove-Item -Recurse -Force .\data
```

Then start the backend again. Hibernate will recreate the H2 tables with the updated user-specific watchlist structure.

## Step 15: Portfolio Tracker

StockSense AI now includes a user-specific portfolio tracker.

What it does:

- Logged-in users can add or update stock holdings.
- Each holding belongs to the currently logged-in user.
- Users only see their own portfolio.
- Different users can track the same stock independently.
- Portfolio endpoints require a JWT token.
- Stock search, analysis, and charts remain public.

Protected portfolio endpoints:

```http
GET /api/portfolio
POST /api/portfolio
DELETE /api/portfolio/{symbol}
```

These requests must include:

```http
Authorization: Bearer YOUR_TOKEN_HERE
```

Add or update request body:

```json
{
  "symbol": "AAPL",
  "quantity": 10,
  "buyPrice": 150
}
```

Example portfolio response shape:

```json
{
  "totalInvested": 1500.0000,
  "totalCurrentValue": 2982.1000,
  "totalProfitLoss": 1482.1000,
  "totalProfitLossPercent": 98.8067,
  "holdings": [
    {
      "symbol": "AAPL",
      "quantity": 10.0000,
      "buyPrice": 150.0000,
      "currentPrice": 298.2100,
      "investedAmount": 1500.0000,
      "currentValue": 2982.1000,
      "profitLoss": 1482.1000,
      "profitLossPercent": 98.8067,
      "signal": "WARNING",
      "riskLevel": "HIGH"
    }
  ]
}
```

### Portfolio Calculations

- `investedAmount = quantity * buyPrice`
- `currentValue = quantity * currentPrice`
- `profitLoss = currentValue - investedAmount`
- `profitLossPercent = (profitLoss / investedAmount) * 100`

The backend uses the existing stock analysis logic to get the latest analyzed current price, signal, and risk level for each holding. This may call the stock data provider, so demo mode and caching are still useful when testing.

### How to Test Portfolio

1. Start the backend and frontend.
2. Register or login.
3. In the `My Portfolio` section, add a holding such as `AAPL`, quantity `10`, buy price `150`.
4. Confirm total invested, current value, and profit/loss appear.
5. Add another symbol such as `MSFT`.
6. Update an existing symbol by submitting it again with a different quantity or buy price.
7. Remove a holding.
8. Logout and login as another user.
9. Confirm the second user has a separate portfolio.
10. Confirm public stock search and chart still work while logged out.

## Step 16: Live Updates

StockSense AI now includes safe live updates using frontend polling.

What it does:

- Adds a `Live Updates` ON/OFF toggle.
- Adds refresh interval choices: 1 minute, 5 minutes, and 15 minutes.
- Defaults to Live Updates OFF and a 5-minute interval.
- Adds a `Refresh Now` button for manual refresh.
- Shows `Last updated` and `Next refresh` times.
- Keeps the previous displayed data if a refresh fails.

When live updates are ON, the frontend safely polls:

```http
GET /api/stocks/{symbol}/analysis?days=100
GET /api/stocks/{symbol}/history?days=100
```

If the user is logged in, it also refreshes:

```http
GET /api/watchlist/analysis
GET /api/portfolio
```

### API Safety

Live updates do not bypass the backend cache. The backend still uses the existing 15-minute in-memory cache for stock data, so repeated frontend refreshes do not automatically force new Alpha Vantage requests every time.

The frontend also avoids unnecessary refreshes by checking that:

- A stock symbol is selected.
- A refresh is not already loading.
- The page is open.
- Live updates are enabled.

No WebSockets are used in this step.

### Refresh Failures

If a refresh fails, the app keeps the old displayed analysis, chart, recommendations, and portfolio data visible.

Friendly messages include:

- `Could not refresh latest data. Showing previous results.`
- `Stock data provider limit reached. Try again later or use demo mode.`
- `Backend is not running. Please start the Spring Boot server.`

### How to Test Live Updates

1. Start the backend and frontend.
2. Analyze a stock such as `AAPL`.
3. Click `Refresh Now`.
4. Confirm the analysis, chart, recommendations, and portfolio refresh.
5. Turn Live Updates ON.
6. Choose a 1-minute interval for testing.
7. Confirm `Next refresh` shows the upcoming refresh time.
8. Wait for the refresh and confirm `Last updated` changes.
9. Stop the backend briefly and confirm the app keeps old data with a friendly warning.
10. Turn Live Updates OFF and confirm the next refresh time changes to `Off`.

## Step 17: Best Stocks Today Screener

StockSense AI now includes a `Best Stocks Today` screener.

This feature does not depend on the user's watchlist. It scans a predefined stock universe, analyzes each stock, scores them, ranks them, and shows top-ranked candidates based on current technical analysis.

This is educational analysis only and is not financial advice.

Default symbols:

```text
AAPL, MSFT, TSLA, GOOGL, AMZN, NVDA, META, AMD, NFLX, JPM
```

Backend endpoint:

```http
GET /api/stocks/best-today
```

Optional limit:

```http
GET /api/stocks/best-today?limit=5
```

Optional custom symbols and limit:

```http
GET /api/stocks/best-today?symbols=AAPL,MSFT,TSLA,NVDA&limit=3
```

The endpoint analyzes each symbol using the same historical price and stock analysis logic used elsewhere in the app. It calculates a 0-100 score, sorts results from highest to lowest, assigns ranks, and returns the requested top results.

Scoring uses the existing educational recommendation logic:

- BUY signals add points.
- HOLD signals receive a medium score.
- SELL and WARNING signals reduce the score.
- LOW risk increases the score.
- HIGH risk reduces the score.
- UPWARD trend increases the score.
- DOWNWARD trend reduces the score.
- RSI between 40 and 70 increases the score.
- RSI above 70 reduces the score.
- High volatility reduces the score.
- Forecast price above current price increases the score.

Response shape:

```json
{
  "stocks": [
    {
      "rank": 1,
      "symbol": "AAPL",
      "currentPrice": 298.21,
      "movingAverage20": 280.0465,
      "movingAverage50": 265.3904,
      "rsi": 58.5125,
      "volatilityPercent": 1.4661,
      "forecastPrice": 304.1742,
      "trendDirection": "UPWARD",
      "signal": "BUY",
      "riskLevel": "LOW",
      "score": 100,
      "signalExplanation": "The stock is trading above its 50-day moving average...",
      "provider": "alphavantage",
      "error": null
    }
  ],
  "disclaimer": "This is educational analysis only and not financial advice."
}
```

If one stock fails because of an API limit, invalid data, or another stock provider issue, the endpoint returns an error for that symbol and continues ranking the remaining stocks.

### API Safety

Best Stocks Today uses the existing backend stock data cache and demo mode support. The frontend does not auto-refresh this section:

- Use `Find Best Stocks` for manual refresh.
- The backend does not bypass the Alpha Vantage cache.
- If one stock fails because of an API limit or invalid data, the response includes an error for that stock and continues with the rest.

### How to Test Best Stocks Today

Backend:

```text
http://localhost:8080/api/stocks/best-today
http://localhost:8080/api/stocks/best-today?limit=5
http://localhost:8080/api/stocks/best-today?symbols=AAPL,MSFT,TSLA,NVDA&limit=3
```

Frontend:

1. Start the backend and frontend.
2. Open `http://localhost:5173`.
3. Find the `Best Stocks Today` section.
4. Click `Find Best Stocks`.
5. Confirm ranked cards show symbol, price, signal, risk level, trend, RSI, volatility, score, and explanation.
6. Click `Analyze` on a stock and confirm the full analysis dashboard and chart load for that symbol.
7. If the provider limit is reached, enable demo mode and restart the backend.

## Step 18: Sector Comparison

StockSense AI now includes a sector comparison feature.

This is educational analysis only and is not financial advice. The section shows top-ranked sectors based on current technical analysis, not guaranteed future performance.

Predefined sector groups:

- `Technology`: AAPL, MSFT, NVDA, AMD, META, GOOGL
- `Consumer`: AMZN, NFLX, TSLA, MCD, NKE
- `Finance`: JPM, BAC, GS, MS, V
- `Healthcare`: JNJ, PFE, UNH, ABBV, MRK
- `Energy`: XOM, CVX, COP, SLB

Backend endpoint:

```http
GET /api/sectors/compare
```

Optional single-sector filter:

```http
GET /api/sectors/compare?sector=Technology
```

The backend analyzes each stock in each sector using the existing stock analysis logic, then calculates:

- Average score
- Average RSI
- Average volatility
- Average forecast upside percentage
- BUY/HOLD/SELL/WARNING counts
- High-risk stock count
- Top stock and weakest stock
- Sector signal
- Sector risk level

Sector scoring uses the same stock scoring logic as Best Stocks Today. The sector `averageScore` is the average score from successfully analyzed stocks.

Sector signal:

- `STRONG`: average score is at least 70, BUY count is stronger than SELL/WARNING count, and sector risk is not high.
- `NEUTRAL`: mixed signals and average score generally between 45 and 69.
- `WEAK`: average score below 45 or SELL/WARNING count is stronger than BUY count.
- `HIGH_RISK`: multiple WARNING or HIGH-risk stocks.

Sector risk:

- `LOW`: low average volatility and few high-risk stocks.
- `MEDIUM`: mixed volatility or one high-risk/warning stock.
- `HIGH`: high average volatility or multiple WARNING/HIGH-risk stocks.

If one stock fails because of API limits or invalid data, the sector endpoint includes an error for that stock and continues analyzing the rest. Sector averages are calculated only from successfully analyzed stocks.

If the API limit is reached, a sector may show partial data. The response includes:

- `successfulStockCount`
- `failedStockCount`
- `totalStockCount`
- `partialData`
- `sectorErrorMessage`

If all stocks in a sector fail, the sector is marked as `UNAVAILABLE` with risk level `UNKNOWN` instead of showing misleading 0.00 averages.

### API Safety

Sector Comparison uses the existing backend stock data cache and demo mode support. It does not bypass Alpha Vantage caching and should be manually refreshed from the frontend using `Compare Sectors`.

To test all sectors without using Alpha Vantage API calls, enable demo mode in `application.properties`:

```properties
stock.api.demo-mode=true
```

Then restart the Spring Boot backend.

### How to Test Sector Comparison

Backend:

```text
http://localhost:8080/api/sectors/compare
http://localhost:8080/api/sectors/compare?sector=Technology
```

Frontend:

1. Start the backend and frontend.
2. Open `http://localhost:5173`.
3. Find the `Sector Comparison` section.
4. Click `Compare Sectors`.
5. Confirm sector cards show rank, average score, signal, risk, averages, counts, top stock, weakest stock, and summary.
6. Click `View Details` to see stocks inside the sector.
7. Click `Analyze` on a sector stock and confirm the full analysis dashboard and chart load.
8. If the provider limit is reached, enable demo mode and restart the backend.

## Step 19: News Sentiment Analysis

StockSense AI now includes a news sentiment feature for the selected stock symbol.

This is educational analysis only and is not financial advice. News sentiment can help describe recent market tone, but it does not guarantee price movement.

Backend endpoint:

```http
GET /api/stocks/{symbol}/news-sentiment
```

Example:

```text
http://localhost:8080/api/stocks/AAPL/news-sentiment
```

The backend uses the Alpha Vantage `NEWS_SENTIMENT` API with the existing `stock.api.key`. It converts recent news articles into:

- `POSITIVE`
- `NEUTRAL`
- `NEGATIVE`
- `MIXED` for the overall result when article signals are split

The response includes:

- Overall sentiment
- Overall sentiment score
- Positive, neutral, and negative article counts
- Recent article cards
- Sentiment summary
- Provider
- Educational disclaimer

### News Sentiment Caching

News sentiment results are cached in memory by stock symbol for 30 minutes. This helps avoid repeated calls to the news provider and reduces the chance of hitting API limits.

### Demo Mode

If Alpha Vantage reaches its API limit, enable demo mode:

```properties
stock.api.demo-mode=true
```

Then restart the backend. Demo mode returns sample news sentiment for common stocks such as AAPL, MSFT, TSLA, NVDA, AMZN, GOOGL, and META, and it also works for other valid symbols.

### How to Test News Sentiment

Backend:

```text
http://localhost:8080/api/stocks/AAPL/news-sentiment
```

Frontend:

1. Start the backend and frontend.
2. Open `http://localhost:5173`.
3. Enter a stock symbol such as `AAPL`.
4. Click `Analyze`.
5. Confirm the dashboard loads stock analysis, chart data, and the `News Sentiment` section.
6. Click `Refresh News Sentiment` to manually reload news sentiment for the selected stock.

## Step 20: AI-Generated Stock Summary

StockSense AI now includes an AI-style stock summary feature.

For now, the summary is generated by backend rule-based logic. It does not use an external AI API yet, but the code is separated into a service so an AI provider can be added later.

This is educational analysis only and is not financial advice. The summary explains current technical and news conditions, but it does not guarantee future price movement.

Backend endpoint:

```http
GET /api/stocks/{symbol}/summary
```

Example:

```text
http://localhost:8080/api/stocks/AAPL/summary
```

The summary combines:

- Technical analysis
- Signal and risk level
- Trend direction
- Forecast price
- RSI
- Moving averages
- Volatility
- News sentiment when available

The response includes:

- Summary title
- Overall summary
- Technical summary
- Risk summary
- News summary
- Action summary
- Key strengths
- Key risks
- Signal, risk level, trend, and overall sentiment
- Educational disclaimer

If news sentiment cannot be loaded, the backend still returns the technical summary and sets the news summary to:

```text
News sentiment data is currently unavailable.
```

### Summary Caching

Stock summaries are cached in memory by symbol for 15 minutes. This helps avoid repeated calls to the stock and news APIs because the summary depends on existing analysis and news data.

### How to Test AI Stock Summary

Backend:

```text
http://localhost:8080/api/stocks/AAPL/summary
```

Frontend:

1. Start the backend and frontend.
2. Open `http://localhost:5173`.
3. Enter a stock symbol such as `AAPL`.
4. Click `Analyze`.
5. Confirm the `AI Stock Summary` section shows the summary title, technical view, risk view, news view, action view, key strengths, and key risks.
6. Click `Refresh Summary` to manually regenerate the summary for the selected stock.

## Step 21: Company Fundamentals

StockSense AI now includes a company fundamentals section for the selected stock symbol.

This is educational analysis only and is not financial advice. Fundamentals can help users understand a company's business and valuation profile, but they do not guarantee future stock performance.

Backend endpoint:

```http
GET /api/stocks/{symbol}/fundamentals
```

Example:

```text
http://localhost:8080/api/stocks/AAPL/fundamentals
```

The backend uses Alpha Vantage Company Overview data with:

```text
function=OVERVIEW
```

The response includes company profile and fundamentals such as:

- Company name, description, exchange, sector, industry, country, and currency
- Market capitalization
- PE ratio, forward PE, PEG ratio, price to sales, price to book, EV to revenue, and EV to EBITDA
- EPS, profit margin, operating margin, return on assets, and return on equity
- Revenue TTM, gross profit TTM, revenue per share, earnings growth, and revenue growth
- Beta, 52-week high/low, 50-day moving average, 200-day moving average, analyst target price, and shares outstanding
- Dividend per share and dividend yield

Missing values such as `None`, `-`, or blank strings are returned as `null`, and the frontend displays them as `N/A`.

### Fundamentals Caching

Company fundamentals are cached in memory by symbol for 24 hours. Fundamentals usually do not change minute by minute, so this protects the Alpha Vantage API limit.

### Demo Mode

If the API limit is reached, enable demo mode:

```properties
stock.api.demo-mode=true
```

Then restart the backend. Demo mode returns sample fundamentals for common stocks such as AAPL, MSFT, TSLA, NVDA, AMZN, GOOGL, and META.

### How to Test Company Fundamentals

Backend:

```text
http://localhost:8080/api/stocks/AAPL/fundamentals
```

Frontend:

1. Start the backend and frontend.
2. Open `http://localhost:5173`.
3. Enter a stock symbol such as `AAPL`.
4. Click `Analyze`.
5. Confirm the `Company Fundamentals` section shows company info, valuation, profitability, growth, stock statistics, and dividend metrics.
6. Click `Refresh Fundamentals` to manually reload fundamentals for the selected stock.

## Step 22: Export Stock Analysis Report as PDF

StockSense AI now allows users to export the currently selected stock analysis as a PDF report.

This report is educational analysis only and is not financial advice. The disclaimer is included clearly in the PDF.

Frontend libraries used:

- `jsPDF`
- `html2canvas`

After pulling these changes, install frontend dependencies:

```powershell
cd frontend
npm.cmd install
```

### How to Export a Report

1. Start the backend and frontend.
2. Open `http://localhost:5173`.
3. Enter a stock symbol such as `AAPL`.
4. Click `Analyze`.
5. Click `Export Report as PDF`.
6. The file downloads as:

```text
StockSenseAI_AAPL_Report.pdf
```

### PDF Sections

The PDF report includes:

- StockSense AI header
- Stock Analysis Report title
- Stock symbol and generation date/time
- Current price
- 20-day and 50-day moving averages
- RSI
- Volatility
- Forecast price
- Trend direction
- Signal and risk level
- Signal explanation
- AI Stock Summary
- Key strengths and key risks
- News sentiment
- Company fundamentals
- Historical closing price chart when chart capture succeeds
- Educational disclaimer

If chart capture fails, the report includes this note:

```text
Historical chart is available in the dashboard.
```

### How to Test PDF Export

Frontend:

```powershell
cd frontend
npm.cmd install
npm.cmd run dev
```

Then open `http://localhost:5173`, analyze a stock, click `Export Report as PDF`, and confirm the downloaded PDF contains the report sections and disclaimer.

## Step 22B: Fintech UI Rebuild + Bull/Bear Market Phase

StockSense AI now uses a professional fintech dashboard layout instead of showing every feature in one long stacked page.

UI changes:

- Logged-out users see a full landing page with login/register forms.
- Logged-in users enter a dashboard with a left sidebar, top header, and focused page sections.
- Sidebar pages include Overview, Analyze Stock, Watchlist, Portfolio, Best Stocks, Sector Comparison, News & Sentiment, Reports, and Settings / Account.
- The Analyze Stock page uses tabs for Summary, Technicals, Fundamentals, News, and Report.
- Analyze buttons from Watchlist, Best Stocks, Sector details, and Portfolio holdings route back to the full stock analysis flow.

### Bull/Bear Market Phase

A new market phase endpoint was added:

```text
GET http://localhost:8080/api/stocks/AAPL/market-phase
```

The response includes:

- `marketPhase`
- `phaseLabel`
- `phaseScore`
- `bullishScore`
- `bearishScore`
- `movingAverage20`
- `movingAverage50`
- `movingAverage200`
- `rsi`
- `volatilityPercent`
- `trendDirection`
- `forecastPrice`
- `keyBullishFactors`
- `keyBearishFactors`

Possible phases:

- `BULL_RUN`
- `EARLY_BULLISH`
- `BEAR_RUN`
- `EARLY_BEARISH`
- `CORRECTION`
- `RECOVERY`
- `SIDEWAYS`
- `HIGH_VOLATILITY`

Market phase is calculated from historical prices and existing analysis values such as moving averages, trend direction, RSI, volatility, and forecast price. Results are cached for 15 minutes to protect the stock API limit.

### Demo Mode

If Alpha Vantage limits are reached, enable demo mode:

```properties
stock.api.demo-mode=true
```

Demo mode uses generated sample historical prices, so the market phase and dashboard sections can still be tested without live API calls.

### How to Test Step 22B

1. Start the backend.
2. Start the frontend.
3. Open `http://localhost:5173`.
4. Register or login.
5. Confirm the sidebar dashboard appears.
6. Go to `Analyze Stock`.
7. Analyze a symbol such as `AAPL`.
8. Confirm the Market Phase card appears in the Summary tab.
9. Test Analyze buttons from Watchlist, Best Stocks, Sector Comparison details, and Portfolio holdings.
10. Open `Reports` and export the PDF report.

StockSense AI provides educational analysis only and is not financial advice.

## Step 23: Deployment

StockSense AI is prepared for separate frontend and backend deployment.

Important deployment decision:

- Deploy the React/Vite frontend on Netlify.
- Do not deploy the Spring Boot backend on Netlify.
- Deploy the Spring Boot backend on a Java backend host such as Render, Railway, or another Java-compatible platform.
- The Netlify frontend calls the deployed backend using a Vite environment variable.

### Frontend Deployment on Netlify

1. Push the project to GitHub.
2. In Netlify, choose `Add new site` and import the GitHub repository.
3. Use these Netlify build settings:

```text
Base directory: frontend
Build command: npm run build
Publish directory: dist
```

4. Add this Netlify environment variable:

```text
VITE_API_BASE_URL=https://YOUR_BACKEND_URL
```

Example:

```text
VITE_API_BASE_URL=https://stocksense-ai-backend.onrender.com
```

The frontend uses this value through:

```js
import.meta.env.VITE_API_BASE_URL
```

For local development, the frontend falls back to:

```text
http://localhost:8080
```

### Netlify Config

The frontend includes:

```text
frontend/netlify.toml
```

It contains:

```toml
[build]
  command = "npm run build"
  publish = "dist"

[[redirects]]
  from = "/*"
  to = "/index.html"
  status = 200
```

The redirect keeps the React app working after browser refreshes.

### Frontend Environment Example

The frontend includes:

```text
frontend/.env.example
```

For local development, create a local `.env` file if needed:

```text
VITE_API_BASE_URL=http://localhost:8080
```

Do not store real secrets in frontend environment files. Frontend variables are visible in the browser.

### Backend Deployment

Deploy the Spring Boot backend separately on Render, Railway, or another Java backend host.

Set these backend environment variables:

```text
STOCK_API_KEY=YOUR_ALPHA_VANTAGE_API_KEY
STOCK_API_PROVIDER=alphavantage
STOCK_API_DEMO_MODE=false
JWT_SECRET=CHANGE_THIS_TO_A_LONG_RANDOM_SECRET
JWT_EXPIRATION_MS=86400000
FRONTEND_ALLOWED_ORIGIN=https://YOUR_NETLIFY_SITE_URL
```

Example:

```text
FRONTEND_ALLOWED_ORIGIN=https://stocksense-ai.netlify.app
```

The backend reads these values from `application.properties` using environment-variable placeholders.

### Local Backend Environment Variables

Because real secrets should not be committed, set your API key locally before running the backend.

PowerShell example:

```powershell
$env:STOCK_API_KEY="YOUR_ALPHA_VANTAGE_API_KEY"
$env:JWT_SECRET="CHANGE_THIS_TO_A_LONG_RANDOM_SECRET"
mvn.cmd spring-boot:run
```

### CORS

The backend allows browser requests from:

```properties
frontend.allowed-origin=${FRONTEND_ALLOWED_ORIGIN:http://localhost:5173}
```

Local frontend:

```text
http://localhost:5173
```

Production frontend:

```text
https://YOUR_NETLIFY_SITE_URL
```

### Database Note

The app currently uses H2 file-based database storage:

```text
jdbc:h2:file:./data/stocksense
```

H2 is useful for development and demos, but it is not ideal for production because deployed server storage may reset or be ephemeral.

For production, use a managed database such as:

- PostgreSQL on Render
- PostgreSQL on Railway
- Supabase
- Neon
- MySQL on a managed database provider

Database migration is not included in this step.

### Build Frontend Locally

From the project root:

```powershell
cd frontend
npm.cmd install
npm.cmd run build
```

### Run Locally

Backend:

```powershell
cd C:\Users\Admin\OneDrive\Documents\Program
$env:STOCK_API_KEY="YOUR_ALPHA_VANTAGE_API_KEY"
$env:JWT_SECRET="CHANGE_THIS_TO_A_LONG_RANDOM_SECRET"
mvn.cmd spring-boot:run
```

Frontend:

```powershell
cd C:\Users\Admin\OneDrive\Documents\Program\frontend
npm.cmd run dev
```

Open:

```text
http://localhost:5173
```

### Test After Deployment

After frontend and backend are deployed:

1. Open the Netlify frontend URL.
2. Register or login.
3. Analyze `AAPL`.
4. Confirm the historical chart loads.
5. Add a stock to the watchlist.
6. Add a portfolio holding.
7. Refresh Best Stocks Today.
8. Compare sectors.
9. Check News Sentiment.
10. Check AI Stock Summary.
11. Check Company Fundamentals.
12. Check Bull/Bear Market Phase.
13. Export a PDF report.

StockSense AI provides educational analysis only and is not financial advice.

## How to Run the Backend

Make sure Java 17 and Maven are installed.

From the project root, run:

```bash
mvn spring-boot:run
```

The backend will start on:

```text
http://localhost:8080
```

## How to Run the Frontend

From the project root, run:

```bash
cd frontend
npm.cmd run dev
```

The frontend usually starts on:

```text
http://localhost:5173
```

## How to Test the Health Endpoint

Open this URL in a browser:

```text
http://localhost:8080/api/health
```

Or test it from the terminal:

```bash
curl http://localhost:8080/api/health
```

## How to Test the Stock Endpoint

Open this URL in a browser:

```text
http://localhost:8080/api/stocks/AAPL
```

Or test it from the terminal:

```bash
curl http://localhost:8080/api/stocks/AAPL
```

## How to Test the Historical Price Endpoint

Open this URL in a browser:

```text
http://localhost:8080/api/stocks/AAPL/history?days=100
```

Or test it from the terminal:

```bash
curl "http://localhost:8080/api/stocks/AAPL/history?days=100"
```

## How to Test the Analysis Endpoint

Open this URL in a browser:

```text
http://localhost:8080/api/stocks/AAPL/analysis?days=100
```

Or test it from the terminal:

```bash
curl "http://localhost:8080/api/stocks/AAPL/analysis?days=100"
```

To test safely without spending Alpha Vantage requests, turn on demo mode first:

```properties
stock.api.demo-mode=true
```

Then restart the backend and open:

```text
http://localhost:8080/api/stocks/AAPL/analysis?days=100
```
