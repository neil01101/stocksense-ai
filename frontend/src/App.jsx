import React, { useEffect, useRef, useState } from "react";
import html2canvas from "html2canvas";
import jsPDF from "jspdf";
import {
  CartesianGrid,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { API_BASE_URL } from "./api/config";
import "./App.css";

const AUTH_TOKEN_KEY = "stocksenseAiToken";

const sampleAnalysis = {
  symbol: "AAPL",
  currentPrice: 298.21,
  movingAverage20: 280.0465,
  movingAverage50: 265.3904,
  rsi: 80.5125,
  volatilityPercent: 1.4661,
  forecastPrice: 304.1742,
  trendDirection: "UPWARD",
  analysisSummary: "The stock is showing an upward trend based on recent closing prices.",
  signal: "WARNING",
  riskLevel: "HIGH",
  signalExplanation:
    "The stock shows upward movement, but RSI is above 70, which may indicate overbought conditions.",
  provider: "alphavantage",
  disclaimer: "This is educational analysis only and not financial advice.",
};

const sampleChartData = [
  { date: "2026-03-05", closePrice: 260.29 },
  { date: "2026-03-12", closePrice: 264.12 },
  { date: "2026-03-19", closePrice: 271.48 },
  { date: "2026-03-26", closePrice: 276.83 },
  { date: "2026-04-02", closePrice: 282.64 },
  { date: "2026-04-09", closePrice: 286.91 },
  { date: "2026-04-16", closePrice: 291.72 },
  { date: "2026-04-23", closePrice: 294.35 },
  { date: "2026-04-30", closePrice: 296.88 },
  { date: "2026-05-07", closePrice: 298.21 },
];

const emptyPortfolioSummary = {
  totalInvested: 0,
  totalCurrentValue: 0,
  totalProfitLoss: 0,
  totalProfitLossPercent: 0,
  holdings: [],
};

const metrics = [
  { label: "20-Day Moving Average", key: "movingAverage20", helper: "Latest 20 closes" },
  { label: "50-Day Moving Average", key: "movingAverage50", helper: "Latest 50 closes" },
  { label: "RSI", key: "rsi", helper: "Momentum indicator" },
  { label: "Volatility", key: "volatilityPercent", helper: "Recent daily returns", suffix: "%" },
  { label: "Forecast Price", key: "forecastPrice", helper: "Simple trend forecast", prefix: "$" },
  { label: "Trend Direction", key: "trendDirection", helper: "Recent price direction" },
];

const explanationItems = [
  {
    title: "20-Day Moving Average",
    text: "Short-term average closing price.",
  },
  {
    title: "50-Day Moving Average",
    text: "Medium-term average closing price.",
  },
  {
    title: "RSI",
    text: "Momentum indicator. Above 70 may mean overbought, below 30 may mean oversold.",
  },
  {
    title: "Volatility",
    text: "Shows how much the stock price moves.",
  },
  {
    title: "Forecast Price",
    text: "A simple estimate based on recent trend.",
  },
  {
    title: "Trend Direction",
    text: "Shows whether the stock is moving upward, downward, or sideways.",
  },
  {
    title: "Signal",
    text: "The app's rule-based result.",
  },
  {
    title: "Risk Level",
    text: "Estimated risk based on RSI, volatility, and trend.",
  },
  {
    title: "Score",
    text: "Used in watchlist recommendations to rank stocks.",
  },
];

const signalGuideItems = [
  {
    signal: "BUY",
    text: "Stock shows positive technical conditions, but still carries risk.",
  },
  {
    signal: "HOLD",
    text: "Signals are mixed or neutral. It may be better to wait.",
  },
  {
    signal: "SELL",
    text: "Stock shows weak or negative technical conditions.",
  },
  {
    signal: "WARNING",
    text: "Stock may be risky due to overbought conditions, high volatility, or weak trend.",
  },
];

function formatNumber(value, options = {}) {
  if (value === null || value === undefined) {
    return "N/A";
  }

  if (typeof value !== "number") {
    return value;
  }

  return `${options.prefix ?? ""}${value.toLocaleString("en-US", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 4,
  })}${options.suffix ?? ""}`;
}

function formatCompactNumber(value, options = {}) {
  const numberValue = Number(value);
  if (value === null || value === undefined || !Number.isFinite(numberValue)) {
    return "N/A";
  }

  return `${options.prefix ?? ""}${numberValue.toLocaleString("en-US", {
    notation: "compact",
    maximumFractionDigits: 2,
  })}${options.suffix ?? ""}`;
}

function formatCurrencyCompact(value) {
  return formatCompactNumber(value, { prefix: "$" });
}

function formatPercent(value) {
  const numberValue = Number(value);
  if (value === null || value === undefined || !Number.isFinite(numberValue)) {
    return "N/A";
  }

  const percentValue = Math.abs(numberValue) <= 1 ? numberValue * 100 : numberValue;
  return `${percentValue.toLocaleString("en-US", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}%`;
}

function getProfitClass(value) {
  if (Number(value) > 0) {
    return "positive";
  }

  if (Number(value) < 0) {
    return "negative";
  }

  return "neutral";
}

function formatTime(value) {
  if (!value) {
    return "Not yet";
  }

  return value.toLocaleTimeString([], {
    hour: "numeric",
    minute: "2-digit",
  });
}

function formatDateTime(value) {
  if (!value) {
    return new Date().toLocaleString();
  }

  return value.toLocaleString();
}

async function readApiResponse(response, fallbackMessage) {
  const data = await response.json().catch(() => null);

  if (!response.ok) {
    const error = new Error(data?.message || fallbackMessage);
    error.status = response.status;
    throw error;
  }

  return data;
}

function getFriendlyErrorMessage(error) {
  const message = error?.message || "";
  const lowerMessage = message.toLowerCase();

  if (message === "Failed to fetch") {
    return "Backend is not running. Please start the Spring Boot server.";
  }

  if (lowerMessage.includes("api limit") || lowerMessage.includes("too many requests")) {
    return "Stock data provider limit reached. Try again later or enable demo mode.";
  }

  if (lowerMessage.includes("invalid stock symbol") || lowerMessage.includes("invalid stock")) {
    return "Invalid stock symbol. Please check the ticker and try again.";
  }

  if (lowerMessage.includes("invalid email or password")) {
    return "Invalid email or password";
  }

  if (lowerMessage.includes("missing or invalid token") || lowerMessage.includes("invalid token")) {
    return "Your login session is no longer valid. Please login again.";
  }

  return message || "Something went wrong. Please try again.";
}

function getRefreshErrorMessage(error) {
  const message = error?.message || "";
  const lowerMessage = message.toLowerCase();

  if (message === "Failed to fetch") {
    return "Backend is not running. Please start the Spring Boot server.";
  }

  if (lowerMessage.includes("news provider limit")) {
    return "News provider limit reached. Try again later or enable demo mode.";
  }

  if (lowerMessage.includes("api limit") || lowerMessage.includes("too many requests")) {
    return "Stock data provider limit reached. Try again later or use demo mode.";
  }

  return "Could not refresh latest data. Showing previous results.";
}

function getNewsErrorMessage(error) {
  const message = error?.message || "";
  const lowerMessage = message.toLowerCase();

  if (message === "Failed to fetch") {
    return "Backend is not running. Please start the Spring Boot server.";
  }

  if (lowerMessage.includes("news provider limit")
      || lowerMessage.includes("api limit")
      || lowerMessage.includes("too many requests")) {
    return "News provider limit reached. Try again later or enable demo mode.";
  }

  if (lowerMessage.includes("no recent news")) {
    return "No recent news found for this stock.";
  }

  return message || "Could not load news sentiment.";
}

function getSummaryErrorMessage(error) {
  const message = error?.message || "";
  const lowerMessage = message.toLowerCase();

  if (message === "Failed to fetch") {
    return "Backend is not running. Please start the Spring Boot server.";
  }

  if (lowerMessage.includes("api limit")
      || lowerMessage.includes("provider limit")
      || lowerMessage.includes("too many requests")) {
    return "Stock data provider limit reached. Try again later or enable demo mode.";
  }

  if (lowerMessage.includes("not found") || lowerMessage.includes("invalid")) {
    return "Summary is unavailable for this symbol.";
  }

  return message || "Could not generate stock summary.";
}

function getFundamentalsErrorMessage(error) {
  const message = error?.message || "";
  const lowerMessage = message.toLowerCase();

  if (message === "Failed to fetch") {
    return "Backend is not running. Please start the Spring Boot server.";
  }

  if (lowerMessage.includes("api limit")
      || lowerMessage.includes("provider limit")
      || lowerMessage.includes("too many requests")) {
    return "Stock data provider limit reached. Try again later or enable demo mode.";
  }

  if (lowerMessage.includes("unavailable")
      || lowerMessage.includes("not found")
      || lowerMessage.includes("invalid")) {
    return "Company fundamentals are unavailable for this symbol.";
  }

  return message || "Could not load company fundamentals.";
}

function getMarketPhaseErrorMessage(error) {
  const message = error?.message || "";
  const lowerMessage = message.toLowerCase();

  if (message === "Failed to fetch") {
    return "Backend is not running. Please start the Spring Boot server.";
  }

  if (lowerMessage.includes("api limit")
      || lowerMessage.includes("provider limit")
      || lowerMessage.includes("too many requests")) {
    return "Stock data provider limit reached. Showing cached or partial data where available.";
  }

  return message || "Could not load market phase.";
}

function App() {
  const analysisSectionRef = useRef(null);
  const searchSectionRef = useRef(null);
  const chartReportRef = useRef(null);
  const [symbolInput, setSymbolInput] = useState(sampleAnalysis.symbol);
  const [analysis, setAnalysis] = useState(sampleAnalysis);
  const [chartData, setChartData] = useState(sampleChartData);
  const [newsSentiment, setNewsSentiment] = useState(null);
  const [stockSummary, setStockSummary] = useState(null);
  const [companyFundamentals, setCompanyFundamentals] = useState(null);
  const [marketPhase, setMarketPhase] = useState(null);
  const [watchlist, setWatchlist] = useState([]);
  const [recommendations, setRecommendations] = useState([]);
  const [bestStocks, setBestStocks] = useState([]);
  const [bestStocksDisclaimer, setBestStocksDisclaimer] = useState(
    "This is educational analysis only and not financial advice."
  );
  const [sectorComparisons, setSectorComparisons] = useState([]);
  const [sectorDisclaimer, setSectorDisclaimer] = useState(
    "This is educational analysis only and not financial advice."
  );
  const [selectedSectorName, setSelectedSectorName] = useState("");
  const [portfolioSummary, setPortfolioSummary] = useState(emptyPortfolioSummary);
  const [portfolioForm, setPortfolioForm] = useState({ symbol: "", quantity: "", buyPrice: "" });
  const [authMode, setAuthMode] = useState("login");
  const [authForm, setAuthForm] = useState({ name: "", email: "", password: "" });
  const [currentUser, setCurrentUser] = useState(null);
  const [liveUpdatesEnabled, setLiveUpdatesEnabled] = useState(false);
  const [activePage, setActivePage] = useState("overview");
  const [activeAnalysisTab, setActiveAnalysisTab] = useState("summary");
  const [refreshIntervalMinutes, setRefreshIntervalMinutes] = useState(5);
  const [lastUpdatedAt, setLastUpdatedAt] = useState(null);
  const [nextRefreshAt, setNextRefreshAt] = useState(null);
  const [refreshMode, setRefreshMode] = useState(null);
  const [isLoading, setIsLoading] = useState(false);
  const [isChartLoading, setIsChartLoading] = useState(false);
  const [isNewsLoading, setIsNewsLoading] = useState(false);
  const [isSummaryLoading, setIsSummaryLoading] = useState(false);
  const [isFundamentalsLoading, setIsFundamentalsLoading] = useState(false);
  const [isMarketPhaseLoading, setIsMarketPhaseLoading] = useState(false);
  const [isWatchlistLoading, setIsWatchlistLoading] = useState(false);
  const [isRecommendationsLoading, setIsRecommendationsLoading] = useState(false);
  const [isBestStocksLoading, setIsBestStocksLoading] = useState(false);
  const [isSectorsLoading, setIsSectorsLoading] = useState(false);
  const [isPortfolioLoading, setIsPortfolioLoading] = useState(false);
  const [isAuthLoading, setIsAuthLoading] = useState(false);
  const [isPdfGenerating, setIsPdfGenerating] = useState(false);
  const [errorMessage, setErrorMessage] = useState("");
  const [chartErrorMessage, setChartErrorMessage] = useState("");
  const [newsErrorMessage, setNewsErrorMessage] = useState("");
  const [summaryErrorMessage, setSummaryErrorMessage] = useState("");
  const [fundamentalsErrorMessage, setFundamentalsErrorMessage] = useState("");
  const [marketPhaseErrorMessage, setMarketPhaseErrorMessage] = useState("");
  const [watchlistMessage, setWatchlistMessage] = useState("");
  const [watchlistErrorMessage, setWatchlistErrorMessage] = useState("");
  const [recommendationsErrorMessage, setRecommendationsErrorMessage] = useState("");
  const [bestStocksErrorMessage, setBestStocksErrorMessage] = useState("");
  const [bestStocksWarningMessage, setBestStocksWarningMessage] = useState("");
  const [sectorsErrorMessage, setSectorsErrorMessage] = useState("");
  const [sectorsWarningMessage, setSectorsWarningMessage] = useState("");
  const [portfolioMessage, setPortfolioMessage] = useState("");
  const [portfolioErrorMessage, setPortfolioErrorMessage] = useState("");
  const [refreshWarningMessage, setRefreshWarningMessage] = useState("");
  const [authMessage, setAuthMessage] = useState("");
  const [authErrorMessage, setAuthErrorMessage] = useState("");
  const [pdfErrorMessage, setPdfErrorMessage] = useState("");

  useEffect(() => {
    loadCurrentUser();
  }, []);

  useEffect(() => {
    if (!liveUpdatesEnabled) {
      setNextRefreshAt(null);
      return undefined;
    }

    const selectedSymbol = analysis?.symbol || symbolInput;
    if (!selectedSymbol) {
      setNextRefreshAt(null);
      return undefined;
    }

    const intervalMs = refreshIntervalMinutes * 60 * 1000;
    setNextRefreshAt(new Date(Date.now() + intervalMs));

    const intervalId = window.setInterval(() => {
      if (
        isLoading ||
        isChartLoading ||
        isNewsLoading ||
        isSummaryLoading ||
        isFundamentalsLoading ||
        isMarketPhaseLoading ||
        isPdfGenerating ||
        isRecommendationsLoading ||
        isBestStocksLoading ||
        isSectorsLoading ||
        isPortfolioLoading ||
        isAuthLoading
      ) {
        return;
      }

      refreshMarketData({ automatic: true });
      setNextRefreshAt(new Date(Date.now() + intervalMs));
    }, intervalMs);

    return () => window.clearInterval(intervalId);
  }, [
    liveUpdatesEnabled,
    refreshIntervalMinutes,
    analysis?.symbol,
    symbolInput,
    currentUser,
    isLoading,
    isChartLoading,
    isNewsLoading,
    isSummaryLoading,
    isFundamentalsLoading,
    isMarketPhaseLoading,
    isPdfGenerating,
    isRecommendationsLoading,
    isBestStocksLoading,
    isSectorsLoading,
    isPortfolioLoading,
    isAuthLoading,
  ]);

  function getStoredToken() {
    return localStorage.getItem(AUTH_TOKEN_KEY);
  }

  function handleSessionExpired(error) {
    if (error?.status !== 401) {
      return false;
    }

    localStorage.removeItem(AUTH_TOKEN_KEY);
    setCurrentUser(null);
    setWatchlist([]);
    setRecommendations([]);
    setPortfolioSummary(emptyPortfolioSummary);
    setAuthMessage("");
    setAuthErrorMessage("Your session expired. Please log in again.");
    return true;
  }

  async function loadCurrentUser() {
    const token = getStoredToken();

    if (!token) {
      return;
    }

    setIsAuthLoading(true);
    setAuthMessage("");
    setAuthErrorMessage("");

    try {
      const response = await fetch(`${API_BASE_URL}/api/auth/me`, {
        headers: {
          Authorization: `Bearer ${token}`,
        },
      });
      const user = await readApiResponse(response, "Could not verify login session.");
      setCurrentUser(user);
      loadWatchlist(token);
      loadPortfolio(token);
    } catch (error) {
      localStorage.removeItem(AUTH_TOKEN_KEY);
      setCurrentUser(null);
      setWatchlist([]);
      setRecommendations([]);
      setPortfolioSummary(emptyPortfolioSummary);
      setAuthErrorMessage("Your session expired. Please log in again.");
    } finally {
      setIsAuthLoading(false);
    }
  }

  async function loadWatchlist(tokenOverride) {
    const token = tokenOverride || getStoredToken();

    if (!token) {
      setWatchlist([]);
      return;
    }

    try {
      const response = await fetch(`${API_BASE_URL}/api/watchlist`, {
        headers: {
          Authorization: `Bearer ${token}`,
        },
      });
      const data = await readApiResponse(response, "Could not load watchlist.");
      setWatchlist(Array.isArray(data.symbols) ? data.symbols : []);
      setWatchlistErrorMessage("");
    } catch (error) {
      if (handleSessionExpired(error)) {
        return;
      }
      setWatchlistErrorMessage(getFriendlyErrorMessage(error));
    }
  }

  async function loadRecommendations(options = {}) {
    const token = getStoredToken();
    const isRefresh = options.isRefresh === true;

    if (!token || !currentUser) {
      setRecommendations([]);
      setRecommendationsErrorMessage("Please log in to use your personal watchlist.");
      return;
    }

    setIsRecommendationsLoading(true);
    setRecommendationsErrorMessage("");

    try {
      const response = await fetch(`${API_BASE_URL}/api/watchlist/analysis`, {
        headers: {
          Authorization: `Bearer ${token}`,
        },
      });
      const data = await readApiResponse(response, "Could not load recommendations.");
      setRecommendations(Array.isArray(data) ? data : []);
    } catch (error) {
      if (handleSessionExpired(error)) {
        return;
      }
      if (isRefresh) {
        setRefreshWarningMessage(getRefreshErrorMessage(error));
      } else {
        setRecommendationsErrorMessage(getFriendlyErrorMessage(error));
      }
    } finally {
      setIsRecommendationsLoading(false);
    }
  }

  async function loadBestStocks(options = {}) {
    const isRefresh = options.isRefresh === true;

    setIsBestStocksLoading(true);
    setBestStocksErrorMessage("");
    setBestStocksWarningMessage("");

    try {
      const response = await fetch(`${API_BASE_URL}/api/stocks/best-today?limit=5`);
      const data = await readApiResponse(response, "Could not load best stocks today.");
      const stocks = Array.isArray(data.stocks) ? data.stocks : [];

      setBestStocks(stocks);
      setBestStocksDisclaimer(data.disclaimer || "This is educational analysis only and not financial advice.");

      if (stocks.some((stock) => stock.error)) {
        setBestStocksWarningMessage("Some stocks could not be analyzed.");
      }
    } catch (error) {
      const message = getFriendlyErrorMessage(error);
      if (isRefresh) {
        setRefreshWarningMessage(getRefreshErrorMessage(error));
      } else if (message.includes("Stock data provider limit reached")) {
        setBestStocksErrorMessage("Stock data provider limit reached. Try again later or enable demo mode.");
      } else {
        setBestStocksErrorMessage(message || "Could not load best stocks today.");
      }
    } finally {
      setIsBestStocksLoading(false);
    }
  }

  async function loadSectorComparison() {
    setIsSectorsLoading(true);
    setSectorsErrorMessage("");
    setSectorsWarningMessage("");

    try {
      const response = await fetch(`${API_BASE_URL}/api/sectors/compare`);
      const data = await readApiResponse(response, "Could not compare sectors.");
      const sectors = Array.isArray(data.sectors) ? data.sectors : [];

      setSectorComparisons(sectors);
      setSectorDisclaimer(data.disclaimer || "This is educational analysis only and not financial advice.");
      setSelectedSectorName((currentName) => {
        if (currentName && sectors.some((sector) => sector.sectorName === currentName)) {
          return currentName;
        }
        return "";
      });

      if (sectors.some((sector) => sector.partialData || sector.stocks?.some((stock) => stock.error))) {
        setSectorsWarningMessage("Some stocks could not be analyzed.");
      }
    } catch (error) {
      const message = getFriendlyErrorMessage(error);
      if (message.includes("Stock data provider limit reached")) {
        setSectorsErrorMessage("Stock data provider limit reached. Try again later or enable demo mode.");
      } else {
        setSectorsErrorMessage(message || "Could not compare sectors.");
      }
    } finally {
      setIsSectorsLoading(false);
    }
  }

  async function loadNewsSentiment(symbol, options = {}) {
    const isRefresh = options.isRefresh === true;
    const cleanSymbol = (symbol || "").trim().toUpperCase();

    if (!cleanSymbol) {
      setNewsErrorMessage("Please enter a stock symbol before loading news sentiment.");
      return;
    }

    setIsNewsLoading(true);
    if (!isRefresh) {
      setNewsErrorMessage("");
    }

    try {
      const encodedSymbol = encodeURIComponent(cleanSymbol);
      const response = await fetch(`${API_BASE_URL}/api/stocks/${encodedSymbol}/news-sentiment`);
      const data = await readApiResponse(response, "Could not load news sentiment.");
      setNewsSentiment(data);
      setNewsErrorMessage("");
    } catch (error) {
      if (isRefresh) {
        setRefreshWarningMessage(getRefreshErrorMessage(error));
      } else {
        setNewsErrorMessage(getNewsErrorMessage(error));
      }
    } finally {
      setIsNewsLoading(false);
    }
  }

  async function loadStockSummary(symbol, options = {}) {
    const isRefresh = options.isRefresh === true;
    const cleanSymbol = (symbol || "").trim().toUpperCase();

    if (!cleanSymbol) {
      setSummaryErrorMessage("Please enter a stock symbol before generating a summary.");
      return;
    }

    setIsSummaryLoading(true);
    if (!isRefresh) {
      setSummaryErrorMessage("");
    }

    try {
      const encodedSymbol = encodeURIComponent(cleanSymbol);
      const response = await fetch(`${API_BASE_URL}/api/stocks/${encodedSymbol}/summary`);
      const data = await readApiResponse(response, "Could not generate stock summary.");
      setStockSummary(data);
      setSummaryErrorMessage("");
    } catch (error) {
      if (isRefresh) {
        setRefreshWarningMessage(getRefreshErrorMessage(error));
      } else {
        setSummaryErrorMessage(getSummaryErrorMessage(error));
      }
    } finally {
      setIsSummaryLoading(false);
    }
  }

  async function loadCompanyFundamentals(symbol, options = {}) {
    const isRefresh = options.isRefresh === true;
    const cleanSymbol = (symbol || "").trim().toUpperCase();

    if (!cleanSymbol) {
      setFundamentalsErrorMessage("Please enter a stock symbol before loading company fundamentals.");
      return;
    }

    setIsFundamentalsLoading(true);
    if (!isRefresh) {
      setFundamentalsErrorMessage("");
    }

    try {
      const encodedSymbol = encodeURIComponent(cleanSymbol);
      const response = await fetch(`${API_BASE_URL}/api/stocks/${encodedSymbol}/fundamentals`);
      const data = await readApiResponse(response, "Could not load company fundamentals.");
      setCompanyFundamentals(data);
      setFundamentalsErrorMessage("");
    } catch (error) {
      if (isRefresh) {
        setRefreshWarningMessage(getRefreshErrorMessage(error));
      } else {
        setFundamentalsErrorMessage(getFundamentalsErrorMessage(error));
      }
    } finally {
      setIsFundamentalsLoading(false);
    }
  }

  async function loadMarketPhase(symbol, options = {}) {
    const isRefresh = options.isRefresh === true;
    const cleanSymbol = (symbol || "").trim().toUpperCase();

    if (!cleanSymbol) {
      setMarketPhaseErrorMessage("Please enter a stock symbol before loading market phase.");
      return;
    }

    setIsMarketPhaseLoading(true);
    if (!isRefresh) {
      setMarketPhaseErrorMessage("");
    }

    try {
      const encodedSymbol = encodeURIComponent(cleanSymbol);
      const response = await fetch(`${API_BASE_URL}/api/stocks/${encodedSymbol}/market-phase`);
      const data = await readApiResponse(response, "Could not load market phase.");
      setMarketPhase(data);
      setMarketPhaseErrorMessage("");
    } catch (error) {
      if (isRefresh) {
        setRefreshWarningMessage(getRefreshErrorMessage(error));
      } else {
        setMarketPhaseErrorMessage(getMarketPhaseErrorMessage(error));
      }
    } finally {
      setIsMarketPhaseLoading(false);
    }
  }

  async function loadPortfolio(tokenOverride, options = {}) {
    const token = tokenOverride || getStoredToken();
    const isRefresh = options.isRefresh === true;

    if (!token) {
      setPortfolioSummary(emptyPortfolioSummary);
      return;
    }

    setIsPortfolioLoading(true);
    setPortfolioErrorMessage("");

    try {
      const response = await fetch(`${API_BASE_URL}/api/portfolio`, {
        headers: {
          Authorization: `Bearer ${token}`,
        },
      });
      const data = await readApiResponse(response, "Could not load portfolio.");
      setPortfolioSummary({
        ...emptyPortfolioSummary,
        ...data,
        holdings: Array.isArray(data.holdings) ? data.holdings : [],
      });
    } catch (error) {
      if (handleSessionExpired(error)) {
        return;
      }
      if (isRefresh) {
        setRefreshWarningMessage(getRefreshErrorMessage(error));
      } else {
        setPortfolioErrorMessage(getFriendlyErrorMessage(error) || "Could not load portfolio.");
      }
    } finally {
      setIsPortfolioLoading(false);
    }
  }

  async function analyzeSymbol(symbol, options = {}) {
    const isRefresh = options.isRefresh === true;
    const cleanSymbol = (symbol || "").trim().toUpperCase();

    if (!cleanSymbol) {
      setErrorMessage("Please enter a stock symbol.");
      return;
    }

    if (!isRefresh) {
      setRefreshMode(null);
    }
    setIsLoading(true);
    setIsChartLoading(true);
    setIsNewsLoading(true);
    setIsSummaryLoading(true);
    setIsFundamentalsLoading(true);
    setIsMarketPhaseLoading(true);
    setRefreshWarningMessage("");
    if (!isRefresh) {
      setErrorMessage("");
      setChartErrorMessage("");
      setNewsErrorMessage("");
      setSummaryErrorMessage("");
      setFundamentalsErrorMessage("");
      setMarketPhaseErrorMessage("");
    }
    setSymbolInput(cleanSymbol);

    try {
      const encodedSymbol = encodeURIComponent(cleanSymbol);
      const analysisRequest = fetch(`${API_BASE_URL}/api/stocks/${encodedSymbol}/analysis?days=100`);
      const historyRequest = fetch(`${API_BASE_URL}/api/stocks/${encodedSymbol}/history?days=100`).catch(() => null);
      const analysisResponse = await analysisRequest;
      const analysisData = await readApiResponse(
        analysisResponse,
        "Backend returned an error while analyzing the stock."
      );

      setAnalysis(analysisData);

      try {
        const historyResponse = await historyRequest;
        if (!historyResponse?.ok) {
          throw new Error("Historical chart data is not available.");
        }

        const historyData = await historyResponse.json().catch(() => null);

        if (!Array.isArray(historyData?.prices)) {
          throw new Error("Historical chart data is not available.");
        }

        const nextChartData = historyData.prices
          .map((price) => ({
            date: price.date,
            closePrice: Number(price.closePrice),
          }))
          .filter((price) => price.date && Number.isFinite(price.closePrice));

        if (nextChartData.length === 0) {
          throw new Error("Historical chart data is not available.");
        }

        setChartData(nextChartData);
        setChartErrorMessage("");
      } catch {
        if (isRefresh) {
          setRefreshWarningMessage("Could not refresh latest data. Showing previous results.");
        } else {
          setChartErrorMessage("Historical chart data is not available.");
        }
      } finally {
        setIsChartLoading(false);
      }
      await loadNewsSentiment(cleanSymbol, { isRefresh });
      await loadStockSummary(cleanSymbol, { isRefresh });
      await loadCompanyFundamentals(cleanSymbol, { isRefresh });
      await loadMarketPhase(cleanSymbol, { isRefresh });
      setLastUpdatedAt(new Date());

      if (options.scrollToDashboard) {
        requestAnimationFrame(() => {
          analysisSectionRef.current?.scrollIntoView({ behavior: "smooth", block: "start" });
          analysisSectionRef.current?.focus({ preventScroll: true });
        });
      }
    } catch (error) {
      if (isRefresh) {
        setRefreshWarningMessage(getRefreshErrorMessage(error));
      } else {
        setErrorMessage(getFriendlyErrorMessage(error));
      }
      if (options.scrollToSearchOnError) {
        requestAnimationFrame(() => {
          searchSectionRef.current?.scrollIntoView({ behavior: "smooth", block: "start" });
        });
      }
      setIsChartLoading(false);
      setIsNewsLoading(false);
      setIsSummaryLoading(false);
      setIsFundamentalsLoading(false);
      setIsMarketPhaseLoading(false);
    } finally {
      setIsLoading(false);
      if (!isRefresh) {
        setRefreshMode(null);
      }
    }
  }

  async function refreshMarketData(options = {}) {
    const selectedSymbol = (analysis?.symbol || symbolInput || "").trim().toUpperCase();

    if (!selectedSymbol) {
      setRefreshWarningMessage("Please enter a stock symbol before refreshing.");
      return;
    }

    if (
      isLoading ||
      isChartLoading ||
      isNewsLoading ||
      isSummaryLoading ||
      isFundamentalsLoading ||
      isMarketPhaseLoading ||
      isPdfGenerating ||
      isRecommendationsLoading ||
      isBestStocksLoading ||
      isSectorsLoading ||
      isPortfolioLoading ||
      isAuthLoading
    ) {
      return;
    }

    setRefreshWarningMessage("");
    setRefreshMode("refreshing");

    try {
      await analyzeSymbol(selectedSymbol, { isRefresh: true });

      if (currentUser) {
        await Promise.all([
          loadRecommendations({ isRefresh: true }),
          loadPortfolio(undefined, { isRefresh: true }),
        ]);
      }

      if (!options.automatic) {
        const intervalMs = refreshIntervalMinutes * 60 * 1000;
        setNextRefreshAt(liveUpdatesEnabled ? new Date(Date.now() + intervalMs) : null);
      }
    } finally {
      setRefreshMode(null);
    }
  }

  function handleRefreshNow() {
    refreshMarketData();
  }

  function handleRefreshBestStocks() {
    loadBestStocks();
  }

  function handleCompareSectors() {
    loadSectorComparison();
  }

  function handleRefreshNewsSentiment() {
    const selectedSymbol = (analysis?.symbol || symbolInput || "").trim().toUpperCase();
    loadNewsSentiment(selectedSymbol);
  }

  function handleRefreshStockSummary() {
    const selectedSymbol = (analysis?.symbol || symbolInput || "").trim().toUpperCase();
    loadStockSummary(selectedSymbol);
  }

  function handleRefreshFundamentals() {
    const selectedSymbol = (analysis?.symbol || symbolInput || "").trim().toUpperCase();
    loadCompanyFundamentals(selectedSymbol);
  }

  function handleRefreshMarketPhase() {
    const selectedSymbol = (analysis?.symbol || symbolInput || "").trim().toUpperCase();
    loadMarketPhase(selectedSymbol);
  }

  async function handleExportPdfReport() {
    if (!analysis?.symbol) {
      setPdfErrorMessage("Please analyze a stock before exporting.");
      return;
    }

    setIsPdfGenerating(true);
    setPdfErrorMessage("");

    try {
      const pdf = new jsPDF("p", "pt", "a4");
      const pageWidth = pdf.internal.pageSize.getWidth();
      const pageHeight = pdf.internal.pageSize.getHeight();
      const margin = 42;
      const contentWidth = pageWidth - margin * 2;
      let y = margin;

      const ensureSpace = (height = 40) => {
        if (y + height > pageHeight - margin) {
          pdf.addPage();
          y = margin;
        }
      };

      const addText = (text, options = {}) => {
        const fontSize = options.fontSize ?? 10;
        const lineHeight = options.lineHeight ?? fontSize + 5;
        const color = options.color ?? [30, 41, 59];
        const style = options.style ?? "normal";
        const textValue = text || "N/A";
        pdf.setFont("helvetica", style);
        pdf.setFontSize(fontSize);
        pdf.setTextColor(...color);
        const lines = pdf.splitTextToSize(textValue, contentWidth);
        ensureSpace(lines.length * lineHeight + 4);
        pdf.text(lines, margin, y);
        y += lines.length * lineHeight;
      };

      const addHeading = (text) => {
        ensureSpace(34);
        pdf.setFont("helvetica", "bold");
        pdf.setFontSize(15);
        pdf.setTextColor(15, 23, 42);
        pdf.text(text, margin, y);
        y += 22;
      };

      const addKeyValueRows = (rows) => {
        rows.forEach(([label, value]) => {
          ensureSpace(18);
          pdf.setFont("helvetica", "bold");
          pdf.setFontSize(9);
          pdf.setTextColor(71, 85, 105);
          pdf.text(`${label}:`, margin, y);
          pdf.setFont("helvetica", "normal");
          pdf.setTextColor(15, 23, 42);
          pdf.text(String(value ?? "N/A"), margin + 155, y);
          y += 16;
        });
        y += 6;
      };

      const addBullets = (items) => {
        const safeItems = Array.isArray(items) && items.length > 0 ? items : ["N/A"];
        safeItems.forEach((item) => {
          addText(`- ${item}`, { fontSize: 10 });
        });
        y += 4;
      };

      const addDivider = () => {
        ensureSpace(18);
        pdf.setDrawColor(226, 232, 240);
        pdf.line(margin, y, pageWidth - margin, y);
        y += 18;
      };

      pdf.setFillColor(23, 107, 135);
      pdf.rect(0, 0, pageWidth, 78, "F");
      pdf.setTextColor(255, 255, 255);
      pdf.setFont("helvetica", "bold");
      pdf.setFontSize(22);
      pdf.text("StockSense AI", margin, 34);
      pdf.setFontSize(13);
      pdf.text("Stock Analysis Report", margin, 56);
      y = 104;

      addKeyValueRows([
        ["Stock Symbol", analysis.symbol],
        ["Generated", formatDateTime(new Date())],
        ["Current Price", formatNumber(analysis.currentPrice, { prefix: "$" })],
        ["Signal", analysis.signal],
        ["Risk Level", analysis.riskLevel],
        ["Trend Direction", analysis.trendDirection],
      ]);

      addHeading("AI Stock Summary");
      addText(stockSummary?.summaryTitle ?? "Summary is unavailable for this symbol.", {
        fontSize: 12,
        style: "bold",
      });
      addText(stockSummary?.overallSummary ?? "Could not generate stock summary.");
      addText(stockSummary?.actionSummary ?? "No action summary available.");

      addHeading("Key Strengths");
      addBullets(stockSummary?.keyStrengths);
      addHeading("Key Risks");
      addBullets(stockSummary?.keyRisks);

      pdf.addPage();
      y = margin;
      addHeading("Technical Analysis");
      addKeyValueRows([
        ["20-Day Moving Average", formatNumber(analysis.movingAverage20, { prefix: "$" })],
        ["50-Day Moving Average", formatNumber(analysis.movingAverage50, { prefix: "$" })],
        ["RSI", formatNumber(analysis.rsi)],
        ["Volatility", formatNumber(analysis.volatilityPercent, { suffix: "%" })],
        ["Forecast Price", formatNumber(analysis.forecastPrice, { prefix: "$" })],
      ]);
      addText(`Signal explanation: ${analysis.signalExplanation}`);

      addHeading("Historical Closing Price Chart");
      try {
        if (!chartReportRef.current) {
          throw new Error("Chart element not found.");
        }
        const canvas = await html2canvas(chartReportRef.current, {
          backgroundColor: "#ffffff",
          scale: 2,
          useCORS: true,
        });
        const imageData = canvas.toDataURL("image/png");
        const imageWidth = contentWidth;
        const imageHeight = Math.min((canvas.height * imageWidth) / canvas.width, 260);
        ensureSpace(imageHeight + 12);
        pdf.addImage(imageData, "PNG", margin, y, imageWidth, imageHeight);
        y += imageHeight + 18;
      } catch {
        addText("Historical chart is available in the dashboard.");
      }

      addHeading("News Sentiment");
      addKeyValueRows([
        ["Overall Sentiment", newsSentiment?.overallSentiment ?? "N/A"],
        ["Sentiment Score", formatNumber(newsSentiment?.overallSentimentScore)],
        ["Positive Articles", newsSentiment?.positiveCount ?? "N/A"],
        ["Neutral Articles", newsSentiment?.neutralCount ?? "N/A"],
        ["Negative Articles", newsSentiment?.negativeCount ?? "N/A"],
      ]);
      addText(newsSentiment?.sentimentSummary ?? "News sentiment data is currently unavailable.");

      pdf.addPage();
      y = margin;
      addHeading("Company Fundamentals");
      addText(companyFundamentals?.companyName ?? "Company fundamentals are unavailable for this symbol.", {
        fontSize: 12,
        style: "bold",
      });
      addText(companyFundamentals?.description ?? "Company description is unavailable.");
      addDivider();
      addKeyValueRows([
        ["Exchange", companyFundamentals?.exchange],
        ["Sector", companyFundamentals?.sector],
        ["Industry", companyFundamentals?.industry],
        ["Country", companyFundamentals?.country],
        ["Market Cap", formatCurrencyCompact(companyFundamentals?.marketCapitalization)],
        ["Revenue TTM", formatCurrencyCompact(companyFundamentals?.revenueTTM)],
        ["Gross Profit TTM", formatCurrencyCompact(companyFundamentals?.grossProfitTTM)],
        ["PE Ratio", formatNumber(companyFundamentals?.peRatio)],
        ["Forward PE", formatNumber(companyFundamentals?.forwardPE)],
        ["PEG Ratio", formatNumber(companyFundamentals?.pegRatio)],
        ["Price to Sales", formatNumber(companyFundamentals?.priceToSalesRatioTTM)],
        ["Price to Book", formatNumber(companyFundamentals?.priceToBookRatio)],
        ["EV to EBITDA", formatNumber(companyFundamentals?.evToEbitda)],
        ["EPS", formatNumber(companyFundamentals?.eps, { prefix: "$" })],
        ["Profit Margin", formatPercent(companyFundamentals?.profitMargin)],
        ["Operating Margin", formatPercent(companyFundamentals?.operatingMarginTTM)],
        ["Return on Assets", formatPercent(companyFundamentals?.returnOnAssetsTTM)],
        ["Return on Equity", formatPercent(companyFundamentals?.returnOnEquityTTM)],
        ["Beta", formatNumber(companyFundamentals?.beta)],
        ["52-Week High", formatNumber(companyFundamentals?.fiftyTwoWeekHigh, { prefix: "$" })],
        ["52-Week Low", formatNumber(companyFundamentals?.fiftyTwoWeekLow, { prefix: "$" })],
        ["Analyst Target", formatNumber(companyFundamentals?.analystTargetPrice, { prefix: "$" })],
        ["Dividend Per Share", formatNumber(companyFundamentals?.dividendPerShare, { prefix: "$" })],
        ["Dividend Yield", formatPercent(companyFundamentals?.dividendYield)],
      ]);

      addHeading("Educational Disclaimer");
      addText(
        analysis.disclaimer
          || "This app provides educational analysis only and is not financial advice.",
        { fontSize: 11, style: "bold" }
      );
      addText("This report is based on available technical, news, and fundamentals data. It should not be used alone for investment decisions.");

      const fileSymbol = analysis.symbol.replace(/[^A-Z0-9.-]/gi, "").toUpperCase();
      pdf.save(`StockSenseAI_${fileSymbol}_Report.pdf`);
    } catch {
      setPdfErrorMessage("Could not generate PDF report.");
    } finally {
      setIsPdfGenerating(false);
    }
  }

  function handleSectorDetailsToggle(sectorName) {
    setSelectedSectorName((currentName) => (currentName === sectorName ? "" : sectorName));
  }

  function handleSectorStockAnalyze(symbol) {
    const cleanSymbol = (symbol || "").trim().toUpperCase();
    if (cleanSymbol) {
      setSymbolInput(cleanSymbol);
      setActivePage("analyze");
      setActiveAnalysisTab("summary");
      searchSectionRef.current?.scrollIntoView({ behavior: "smooth", block: "start" });
    }
    analyzeSymbol(symbol, { scrollToDashboard: true, scrollToSearchOnError: true });
  }

  function handleAnalyzeFromFeature(symbol) {
    const cleanSymbol = (symbol || "").trim().toUpperCase();
    if (cleanSymbol) {
      setSymbolInput(cleanSymbol);
      setActivePage("analyze");
      setActiveAnalysisTab("summary");
    }
    analyzeSymbol(cleanSymbol, { scrollToDashboard: true, scrollToSearchOnError: true });
  }

  function handleAnalyze(event) {
    event.preventDefault();
    setActivePage("analyze");
    setActiveAnalysisTab("summary");
    analyzeSymbol(symbolInput);
  }

  function handleAuthInputChange(event) {
    const { name, value } = event.target;
    setAuthForm((previousForm) => ({
      ...previousForm,
      [name]: value,
    }));
  }

  function switchAuthMode(nextMode) {
    setAuthMode(nextMode);
    setAuthMessage("");
    setAuthErrorMessage("");
  }

  async function handleAuthSubmit(event) {
    event.preventDefault();
    setIsAuthLoading(true);
    setAuthMessage("");
    setAuthErrorMessage("");

    const endpoint = authMode === "register" ? "register" : "login";
    const requestBody =
      authMode === "register"
        ? authForm
        : { email: authForm.email, password: authForm.password };

    try {
      const response = await fetch(`${API_BASE_URL}/api/auth/${endpoint}`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify(requestBody),
      });
      const data = await readApiResponse(response, "Authentication failed.");

      localStorage.setItem(AUTH_TOKEN_KEY, data.token);
      setCurrentUser(data.user);
      setActivePage("overview");
      setAuthMessage(data.message || (authMode === "register" ? "Registration successful" : "Login successful"));
      setWatchlist([]);
      setRecommendations([]);
      setPortfolioSummary(emptyPortfolioSummary);
      loadWatchlist(data.token);
      loadPortfolio(data.token);
      setAuthForm((previousForm) => ({
        ...previousForm,
        password: "",
      }));
    } catch (error) {
      setAuthErrorMessage(getFriendlyErrorMessage(error));
    } finally {
      setIsAuthLoading(false);
    }
  }

  function handleLogout() {
    localStorage.removeItem(AUTH_TOKEN_KEY);
    setCurrentUser(null);
    setWatchlist([]);
    setRecommendations([]);
    setPortfolioSummary(emptyPortfolioSummary);
    setWatchlistMessage("");
    setWatchlistErrorMessage("");
    setRecommendationsErrorMessage("");
    setPortfolioMessage("");
    setPortfolioErrorMessage("");
    setAuthMessage("You are logged out");
    setAuthErrorMessage("");
    setActivePage("overview");
  }

  function handlePortfolioInputChange(event) {
    const { name, value } = event.target;
    setPortfolioForm((previousForm) => ({
      ...previousForm,
      [name]: value,
    }));
  }

  async function handlePortfolioSubmit(event) {
    event.preventDefault();
    const token = getStoredToken();

    if (!token || !currentUser) {
      setPortfolioErrorMessage("Please log in to track your portfolio.");
      return;
    }

    const cleanSymbol = portfolioForm.symbol.trim().toUpperCase();
    const quantity = Number(portfolioForm.quantity);
    const buyPrice = Number(portfolioForm.buyPrice);

    if (!cleanSymbol || !Number.isFinite(quantity) || quantity <= 0 || !Number.isFinite(buyPrice) || buyPrice <= 0) {
      setPortfolioErrorMessage("Please enter valid quantity and buy price.");
      return;
    }

    setIsPortfolioLoading(true);
    setPortfolioMessage("");
    setPortfolioErrorMessage("");

    try {
      const response = await fetch(`${API_BASE_URL}/api/portfolio`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({
          symbol: cleanSymbol,
          quantity,
          buyPrice,
        }),
      });
      const data = await readApiResponse(response, "Could not update portfolio.");
      setPortfolioSummary({
        ...emptyPortfolioSummary,
        ...data,
        holdings: Array.isArray(data.holdings) ? data.holdings : [],
      });
      setPortfolioForm({ symbol: "", quantity: "", buyPrice: "" });
      setPortfolioMessage(`${cleanSymbol} saved in your portfolio.`);
    } catch (error) {
      if (handleSessionExpired(error)) {
        return;
      }
      setPortfolioErrorMessage(getFriendlyErrorMessage(error));
    } finally {
      setIsPortfolioLoading(false);
    }
  }

  async function handleRemovePortfolioHolding(symbol) {
    const token = getStoredToken();

    if (!token || !currentUser) {
      setPortfolioErrorMessage("Please log in to track your portfolio.");
      return;
    }

    setIsPortfolioLoading(true);
    setPortfolioMessage("");
    setPortfolioErrorMessage("");

    try {
      const response = await fetch(`${API_BASE_URL}/api/portfolio/${encodeURIComponent(symbol)}`, {
        method: "DELETE",
        headers: {
          Authorization: `Bearer ${token}`,
        },
      });
      const data = await readApiResponse(response, "Could not remove portfolio holding.");
      setPortfolioSummary({
        ...emptyPortfolioSummary,
        ...data,
        holdings: Array.isArray(data.holdings) ? data.holdings : [],
      });
      setPortfolioMessage(`${symbol} removed from your portfolio.`);
    } catch (error) {
      if (handleSessionExpired(error)) {
        return;
      }
      setPortfolioErrorMessage(getFriendlyErrorMessage(error));
    } finally {
      setIsPortfolioLoading(false);
    }
  }

  async function handleAddToWatchlist() {
    const token = getStoredToken();

    if (!token || !currentUser) {
      setWatchlistErrorMessage("Please log in to use your personal watchlist.");
      return;
    }

    const cleanSymbol = symbolInput.trim().toUpperCase();

    if (!cleanSymbol) {
      setWatchlistErrorMessage("Please enter a stock symbol before adding to watchlist.");
      return;
    }

    setIsWatchlistLoading(true);
    setWatchlistMessage("");
    setWatchlistErrorMessage("");

    try {
      const response = await fetch(`${API_BASE_URL}/api/watchlist`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({ symbol: cleanSymbol }),
      });
      const data = await readApiResponse(response, "Could not add symbol to watchlist.");

      setWatchlist(Array.isArray(data.symbols) ? data.symbols : []);
      setWatchlistMessage(data.message || `${cleanSymbol} added to watchlist.`);
      setSymbolInput(cleanSymbol);
      loadRecommendations();
    } catch (error) {
      if (handleSessionExpired(error)) {
        return;
      }
      setWatchlistErrorMessage(getFriendlyErrorMessage(error));
    } finally {
      setIsWatchlistLoading(false);
    }
  }

  async function handleRemoveFromWatchlist(symbol) {
    const token = getStoredToken();

    if (!token || !currentUser) {
      setWatchlistErrorMessage("Please log in to use your personal watchlist.");
      return;
    }

    setIsWatchlistLoading(true);
    setWatchlistMessage("");
    setWatchlistErrorMessage("");

    try {
      const response = await fetch(`${API_BASE_URL}/api/watchlist/${encodeURIComponent(symbol)}`, {
        method: "DELETE",
        headers: {
          Authorization: `Bearer ${token}`,
        },
      });
      const data = await readApiResponse(response, "Could not remove symbol from watchlist.");

      setWatchlist(Array.isArray(data.symbols) ? data.symbols : []);
      setWatchlistMessage(data.message || `${symbol} removed from watchlist.`);
      loadRecommendations();
    } catch (error) {
      if (handleSessionExpired(error)) {
        return;
      }
      setWatchlistErrorMessage(getFriendlyErrorMessage(error));
    } finally {
      setIsWatchlistLoading(false);
    }
  }

  const recommendationGroups = [
    {
      title: "Best Candidates",
      description: "BUY signals with stronger scores.",
      items: recommendations.filter((item) => item.signal === "BUY" && item.riskLevel !== "HIGH" && !item.error),
    },
    {
      title: "Hold / Neutral",
      description: "Mixed or neutral setups.",
      items: recommendations.filter((item) => item.signal === "HOLD" && item.riskLevel !== "HIGH" && !item.error),
    },
    {
      title: "Sell / Caution",
      description: "SELL signals or weaker technical setups.",
      items: recommendations.filter((item) => item.signal === "SELL" && item.riskLevel !== "HIGH" && !item.error),
    },
    {
      title: "High Risk Warnings",
      description: "WARNING signals, high-risk stocks, or symbols that could not be analyzed.",
      items: recommendations.filter((item) => item.signal === "WARNING" || item.riskLevel === "HIGH" || item.error),
    },
  ];

  const navigationItems = [
    { id: "overview", label: "Overview" },
    { id: "analyze", label: "Analyze Stock" },
    { id: "watchlist", label: "Watchlist" },
    { id: "portfolio", label: "Portfolio" },
    { id: "best", label: "Best Stocks" },
    { id: "sectors", label: "Sector Comparison" },
    { id: "news", label: "News & Sentiment" },
    { id: "reports", label: "Reports" },
    { id: "settings", label: "Settings / Account" },
  ];
  const latestBestStock = bestStocks.find((stock) => !stock.error);
  const highRiskWarnings = [
    ...recommendations.filter((item) => item.riskLevel === "HIGH" || item.signal === "WARNING"),
    ...bestStocks.filter((item) => item.riskLevel === "HIGH" || item.signal === "WARNING"),
  ].length;
  const marketMood = marketPhase?.marketPhase?.includes("BULL")
    ? "Bullish"
    : marketPhase?.marketPhase?.includes("BEAR")
      ? "Bearish"
      : marketPhase?.marketPhase === "HIGH_VOLATILITY"
        ? "High Risk"
        : "Neutral";
  const pageTitles = {
    overview: "Overview",
    analyze: "Analyze Stock",
    watchlist: "Watchlist",
    portfolio: "Portfolio",
    best: "Best Stocks",
    sectors: "Sector Comparison",
    news: "News & Sentiment",
    reports: "Reports",
    settings: "Settings / Account",
  };
  const analysisTabs = [
    { id: "summary", label: "Summary" },
    { id: "technicals", label: "Technicals" },
    { id: "fundamentals", label: "Fundamentals" },
    { id: "news", label: "News" },
    { id: "report", label: "Report" },
  ];

  if (!currentUser) {
    return (
      <main className="landing-shell">
        <section className="landing-hero">
          <div className="landing-copy">
            <div className="brand-mark">SS</div>
            <p className="landing-kicker">StockSense AI</p>
            <h1>AI-powered stock analysis for smarter market decisions</h1>
            <p>
              Analyze stocks, track your portfolio, compare sectors, and understand market signals in one dashboard.
            </p>
            <div className="landing-highlights">
              <span>Bull/Bear market phase</span>
              <span>Technical signals</span>
              <span>Portfolio tracking</span>
              <span>PDF reports</span>
            </div>
            <p className="landing-disclaimer">Educational analysis only. Not financial advice.</p>
          </div>

          <section className="landing-auth-card" aria-label="Login or register">
            <div className="auth-tabs">
              <button
                type="button"
                className={authMode === "login" ? "active" : ""}
                onClick={() => switchAuthMode("login")}
              >
                Login
              </button>
              <button
                type="button"
                className={authMode === "register" ? "active" : ""}
                onClick={() => switchAuthMode("register")}
              >
                Register
              </button>
            </div>
            <h2>{authMode === "register" ? "Create your account" : "Welcome back"}</h2>
            <p>Sign in to access your watchlist, portfolio, recommendations, and reports.</p>
            <form className="landing-auth-form" onSubmit={handleAuthSubmit}>
              {authMode === "register" && (
                <input
                  name="name"
                  value={authForm.name}
                  onChange={handleAuthInputChange}
                  placeholder="Name"
                  autoComplete="name"
                />
              )}
              <input
                name="email"
                type="email"
                value={authForm.email}
                onChange={handleAuthInputChange}
                placeholder="Email"
                autoComplete="email"
              />
              <input
                name="password"
                type="password"
                value={authForm.password}
                onChange={handleAuthInputChange}
                placeholder="Password"
                autoComplete={authMode === "register" ? "new-password" : "current-password"}
              />
              <button className="analyze-button" type="submit" disabled={isAuthLoading}>
                {isAuthLoading ? "Please wait..." : authMode === "register" ? "Create account" : "Login"}
              </button>
            </form>
            {authMessage && <p className="auth-message">{authMessage}</p>}
            {authErrorMessage && <p className="auth-error">{authErrorMessage}</p>}
          </section>
        </section>
      </main>
    );
  }

  return (
    <main className={`dashboard-shell page-${activePage} tab-${activeAnalysisTab}`}>
      <aside className="sidebar">
        <div className="sidebar-brand">
          <div className="brand-mark">SS</div>
          <div>
            <strong>StockSense AI</strong>
            <span>Fintech dashboard</span>
          </div>
        </div>
        <nav className="sidebar-nav" aria-label="Main navigation">
          {navigationItems.map((item) => (
            <button
              key={item.id}
              type="button"
              className={activePage === item.id ? "active" : ""}
              onClick={() => setActivePage(item.id)}
            >
              {item.label}
            </button>
          ))}
        </nav>
        <p className="sidebar-disclaimer">Educational analysis only. Not financial advice.</p>
      </aside>

      <div className="dashboard-main">
        <header className="topbar">
          <div>
            <p className="topbar-kicker">{marketMood} market mood</p>
            <h1>{pageTitles[activePage]}</h1>
          </div>
          <div className="topbar-actions">
            <label className="compact-toggle">
              <input
                type="checkbox"
                checked={liveUpdatesEnabled}
                onChange={(event) => setLiveUpdatesEnabled(event.target.checked)}
              />
              <span>Live {liveUpdatesEnabled ? "ON" : "OFF"}</span>
            </label>
            <select
              className="topbar-select"
              value={refreshIntervalMinutes}
              onChange={(event) => setRefreshIntervalMinutes(Number(event.target.value))}
              aria-label="Refresh interval"
            >
              <option value={1}>1 min</option>
              <option value={5}>5 min</option>
              <option value={15}>15 min</option>
            </select>
            <button className="text-button" type="button" onClick={handleRefreshNow}>
              Refresh Now
            </button>
            <div className="topbar-status">
              <span>Updated {formatTime(lastUpdatedAt)}</span>
              <span>Next {liveUpdatesEnabled ? formatTime(nextRefreshAt) : "Off"}</span>
            </div>
            <div className="user-chip">
              <span>{currentUser.name}</span>
              <small>{currentUser.email}</small>
            </div>
            <button className="text-button" type="button" onClick={handleLogout}>
              Logout
            </button>
          </div>
        </header>

        <section className="disclaimer-banner" aria-label="Educational disclaimer">
          This app provides educational analysis only and is not financial advice.
        </section>

        {activePage === "overview" && (
          <section className="overview-panel page-panel" aria-label="Dashboard overview">
            <div className="overview-hero">
              <div>
                <p className="topbar-kicker">Market command center</p>
                <h2>Welcome back, {currentUser.name}</h2>
                <p>Monitor portfolio value, watchlist signals, market phase, and your latest stock analysis from one focused workspace.</p>
              </div>
              <button className="analyze-button" type="button" onClick={() => setActivePage("analyze")}>
                Start Analysis
              </button>
            </div>
            <div className="overview-grid">
              <article>
                <span>Total Portfolio Value</span>
                <strong>{formatCurrencyCompact(portfolioSummary.totalCurrentValue)}</strong>
              </article>
              <article className={getProfitClass(portfolioSummary.totalProfitLoss)}>
                <span>Total Profit/Loss</span>
                <strong>{formatNumber(portfolioSummary.totalProfitLoss, { prefix: "$" })}</strong>
              </article>
              <article>
                <span>Watchlist Count</span>
                <strong>{watchlist.length}</strong>
              </article>
              <article>
                <span>Best Stock Today</span>
                <strong>{latestBestStock?.symbol ?? "N/A"}</strong>
              </article>
              <article>
                <span>Market Mood</span>
                <strong>{marketMood}</strong>
              </article>
              <article>
                <span>High Risk Warnings</span>
                <strong>{highRiskWarnings}</strong>
              </article>
              <article>
                <span>Latest Analyzed Stock</span>
                <strong>{analysis?.symbol ?? "N/A"}</strong>
              </article>
            </div>
          </section>
        )}

        <section className="live-updates-panel compact-live-panel" aria-label="Live update controls">
        <div className="live-updates-header">
          <div>
            <h2>Live Updates</h2>
            <p>Safe polling uses the backend cache to avoid unnecessary stock API calls.</p>
          </div>
          <button
            className="analyze-button"
            type="button"
            onClick={handleRefreshNow}
            disabled={
              isLoading ||
              isChartLoading ||
              isRecommendationsLoading ||
              isBestStocksLoading ||
              isSectorsLoading ||
              isPortfolioLoading ||
              isAuthLoading
            }
          >
            Refresh Now
          </button>
        </div>

        <div className="live-controls">
          <label className="toggle-control">
            <input
              type="checkbox"
              checked={liveUpdatesEnabled}
              onChange={(event) => setLiveUpdatesEnabled(event.target.checked)}
            />
            <span>Live Updates {liveUpdatesEnabled ? "ON" : "OFF"}</span>
          </label>

          <label className="interval-control">
            <span>Refresh interval</span>
            <select
              value={refreshIntervalMinutes}
              onChange={(event) => setRefreshIntervalMinutes(Number(event.target.value))}
            >
              <option value={1}>1 minute</option>
              <option value={5}>5 minutes</option>
              <option value={15}>15 minutes</option>
            </select>
          </label>

          <div className="refresh-times">
            <span>Last updated: {formatTime(lastUpdatedAt)}</span>
            <span>Next refresh: {liveUpdatesEnabled ? formatTime(nextRefreshAt) : "Off"}</span>
          </div>
        </div>

        {refreshWarningMessage && <p className="warning-message">{refreshWarningMessage}</p>}
      </section>

      <section className="search-panel" aria-label="Stock search" ref={searchSectionRef}>
        <form className="search-form" onSubmit={handleAnalyze}>
          <div className="search-field">
            <label htmlFor="stock-symbol">Stock symbol</label>
            <input
              id="stock-symbol"
              value={symbolInput}
              onChange={(event) => setSymbolInput(event.target.value)}
              placeholder="Enter symbol like AAPL, MSFT, TSLA"
              autoComplete="off"
            />
          </div>
          <div className="search-actions">
            <button className="analyze-button" type="submit" disabled={isLoading}>
              {isLoading ? "Analyzing..." : "Analyze"}
            </button>
            <button
              className="secondary-button"
              type="button"
              disabled={!currentUser || isWatchlistLoading}
              onClick={handleAddToWatchlist}
            >
              {isWatchlistLoading ? "Updating..." : "Add to Watchlist"}
            </button>
            <button
              className="secondary-button"
              type="button"
              disabled={!analysis?.symbol || isPdfGenerating}
              onClick={handleExportPdfReport}
            >
              {isPdfGenerating ? "Generating..." : "Export Report as PDF"}
            </button>
          </div>
        </form>
        {isLoading && <p className="status-message">{refreshMode ? "Refreshing latest analysis..." : "Analyzing stock..."}</p>}
        {isChartLoading && <p className="status-message">{refreshMode ? "Updating chart..." : "Loading historical chart..."}</p>}
        {isNewsLoading && <p className="status-message">Loading news sentiment...</p>}
        {isSummaryLoading && <p className="status-message">Generating stock summary...</p>}
        {isFundamentalsLoading && <p className="status-message">Loading company fundamentals...</p>}
        {isPdfGenerating && <p className="status-message">Generating PDF report...</p>}
        {isWatchlistLoading && <p className="status-message">Updating watchlist...</p>}
        {errorMessage && <p className="error-message">{errorMessage}</p>}
        {pdfErrorMessage && <p className="error-message">{pdfErrorMessage}</p>}
        <div className="analysis-tabs" role="tablist" aria-label="Analysis sections">
          {analysisTabs.map((tab) => (
            <button
              key={tab.id}
              type="button"
              className={activeAnalysisTab === tab.id ? "active" : ""}
              onClick={() => setActiveAnalysisTab(tab.id)}
            >
              {tab.label}
            </button>
          ))}
        </div>
      </section>

      <section className="best-stocks-panel" aria-label="Best stocks today">
        <div className="best-stocks-header">
          <div>
            <h2>Best Stocks Today</h2>
            <p>Top-ranked stocks based on current technical analysis.</p>
          </div>
          <button
            className="analyze-button"
            type="button"
            onClick={handleRefreshBestStocks}
            disabled={isBestStocksLoading}
          >
            {isBestStocksLoading ? "Finding..." : "Find Best Stocks"}
          </button>
        </div>

        {isBestStocksLoading && <p className="status-message">Scanning stocks and finding top-ranked candidates...</p>}
        {bestStocksErrorMessage && <p className="error-message">{bestStocksErrorMessage}</p>}
        {bestStocksWarningMessage && <p className="warning-message">{bestStocksWarningMessage}</p>}

        {bestStocks.length === 0 && !isBestStocksLoading ? (
          <p className="empty-watchlist">Refresh to rank popular stocks using the current technical analysis rules.</p>
        ) : (
          <div className="best-stocks-grid">
            {bestStocks.map((stock, index) => (
              <article className="best-stock-card" key={stock.symbol}>
                <div className="best-stock-topline">
                  <span className="rank-badge">#{stock.rank ?? index + 1}</span>
                  <strong>{stock.symbol}</strong>
                  <span className="score-badge">{stock.score ?? 0}</span>
                </div>

                {stock.error ? (
                  <p className="recommendation-error">{stock.error}</p>
                ) : (
                  <>
                    <div className="best-stock-meta">
                      <span>{formatNumber(stock.currentPrice, { prefix: "$" })}</span>
                      <span className={`signal-badge ${stock.signal?.toLowerCase() ?? "hold"}`}>{stock.signal}</span>
                      <span className={`risk-badge ${stock.riskLevel?.toLowerCase() ?? "medium"}`}>{stock.riskLevel}</span>
                      <span>{stock.trendDirection}</span>
                    </div>
                    <div className="best-stock-numbers">
                      <span>RSI <strong>{formatNumber(stock.rsi)}</strong></span>
                      <span>Volatility <strong>{formatNumber(stock.volatilityPercent, { suffix: "%" })}</strong></span>
                    </div>
                    <p>{stock.signalExplanation}</p>
                  </>
                )}

                <button type="button" onClick={() => handleAnalyzeFromFeature(stock.symbol)} disabled={isLoading}>
                  Analyze
                </button>
              </article>
            ))}
          </div>
        )}

        <p className="panel-disclaimer">{bestStocksDisclaimer}</p>
      </section>

      <section className="sector-panel" aria-label="Sector comparison">
        <div className="sector-header">
          <div>
            <h2>Sector Comparison</h2>
            <p>Compare sectors based on current technical analysis.</p>
          </div>
          <button
            className="analyze-button"
            type="button"
            onClick={handleCompareSectors}
            disabled={isSectorsLoading}
          >
            {isSectorsLoading ? "Comparing..." : "Compare Sectors"}
          </button>
        </div>

        {isSectorsLoading && <p className="status-message">Comparing sectors...</p>}
        {sectorsErrorMessage && <p className="error-message">{sectorsErrorMessage}</p>}
        {sectorsWarningMessage && <p className="warning-message">{sectorsWarningMessage}</p>}

        {sectorComparisons.length === 0 && !isSectorsLoading ? (
          <p className="empty-watchlist">Compare predefined sectors to see current technical strength rankings.</p>
        ) : (
          <>
            <div className="sector-grid">
              {sectorComparisons.map((sector) => {
                const isSectorOpen = selectedSectorName === sector.sectorName;
                const sectorStocks = Array.isArray(sector.stocks) ? sector.stocks : [];
                const sectorUnavailable = sector.sectorSignal === "UNAVAILABLE" || sector.successfulStockCount === 0;

                return (
                  <article className={`sector-card ${isSectorOpen ? "open" : ""}`} key={sector.sectorName}>
                    <div className="sector-topline">
                      <span className="rank-badge">#{sector.rank}</span>
                      <strong>{sector.sectorName}</strong>
                      <span className="score-badge">{formatNumber(sector.averageScore)}</span>
                    </div>
                    <div className="sector-badges">
                      <span className={`sector-signal-badge ${sector.sectorSignal?.toLowerCase() ?? "neutral"}`}>
                        {sector.sectorSignal}
                      </span>
                      <span className={`risk-badge ${sector.sectorRiskLevel?.toLowerCase() ?? "medium"}`}>
                        {sector.sectorRiskLevel}
                      </span>
                    </div>
                    <div className="sector-stats">
                      <span>Avg RSI <strong>{formatNumber(sector.averageRsi)}</strong></span>
                      <span>Avg Volatility <strong>{formatNumber(sector.averageVolatility, { suffix: "%" })}</strong></span>
                      <span>BUY/HOLD/SELL/WARNING <strong>{sector.buyCount}/{sector.holdCount}/{sector.sellCount}/{sector.warningCount}</strong></span>
                      <span>Top Stock <strong>{sector.topStock ?? "N/A"}</strong></span>
                      <span>Weakest Stock <strong>{sector.weakestStock ?? "N/A"}</strong></span>
                      <span>Analyzed <strong>{sector.successfulStockCount ?? 0}/{sector.totalStockCount ?? sectorStocks.length}</strong></span>
                    </div>
                    {sector.sectorErrorMessage ? (
                      <p className="sector-warning">{sector.sectorErrorMessage}</p>
                    ) : (
                      <>
                        {sector.partialData && !sectorUnavailable && (
                          <p className="sector-warning">Partial data: some stocks could not be analyzed.</p>
                        )}
                        {sectorUnavailable && (
                          <p className="sector-warning">Sector data unavailable due to API limit or missing data.</p>
                        )}
                      </>
                    )}
                    <p>{sector.sectorSummary}</p>
                    <button
                      type="button"
                      onClick={() => handleSectorDetailsToggle(sector.sectorName)}
                      aria-expanded={isSectorOpen}
                    >
                      {isSectorOpen ? "Hide Details" : "View Details"}
                    </button>

                    {isSectorOpen && (
                      <div className="sector-details">
                        <div className="sector-details-header">
                          <h3>{sector.sectorName} Details</h3>
                          <p>Stocks inside this sector with current technical analysis values.</p>
                        </div>

                        {sectorStocks.length === 0 ? (
                          <p className="empty-watchlist">No stock details available for this sector.</p>
                        ) : (
                          <div className="sector-stock-grid">
                            {sectorStocks.map((stock) => (
                              <div className="sector-stock-card" key={stock.symbol}>
                                <div className="recommendation-topline">
                                  <strong>{stock.symbol}</strong>
                                  {!stock.error && <span className="score-badge">{stock.score ?? "N/A"}</span>}
                                </div>
                                {stock.error ? (
                                  <p className="recommendation-error">{stock.error}</p>
                                ) : (
                                  <>
                                    <div className="recommendation-meta">
                                      <span>{formatNumber(stock.currentPrice, { prefix: "$" })}</span>
                                      <span className={`signal-badge ${stock.signal?.toLowerCase() ?? "hold"}`}>{stock.signal}</span>
                                      <span className={`risk-badge ${stock.riskLevel?.toLowerCase() ?? "medium"}`}>{stock.riskLevel}</span>
                                      <span>{stock.trendDirection}</span>
                                    </div>
                                    <div className="best-stock-numbers">
                                      <span>RSI <strong>{formatNumber(stock.rsi)}</strong></span>
                                      <span>Volatility <strong>{formatNumber(stock.volatilityPercent, { suffix: "%" })}</strong></span>
                                    </div>
                                  </>
                                )}
                                <button
                                  type="button"
                                  onClick={() => handleSectorStockAnalyze(stock.symbol)}
                                  disabled={isLoading || !stock.symbol}
                                >
                                  Analyze
                                </button>
                              </div>
                            ))}
                          </div>
                        )}

                        <button className="text-button" type="button" onClick={() => setSelectedSectorName("")}>
                          Close Details
                        </button>
                      </div>
                    )}
                  </article>
                );
              })}
            </div>
          </>
        )}

        <p className="panel-disclaimer">{sectorDisclaimer}</p>
      </section>

      <section className="watchlist-panel" aria-label="Watchlist">
        <div className="watchlist-header">
          <div>
            <h2>Watchlist</h2>
            <p>{currentUser ? "Saved symbols are stored in your personal watchlist." : "Login to save symbols."}</p>
          </div>
          <button className="text-button" type="button" onClick={() => loadWatchlist()} disabled={!currentUser}>
            Refresh
          </button>
        </div>

        {watchlistMessage && <p className="watchlist-message">{watchlistMessage}</p>}
        {watchlistErrorMessage && <p className="error-message">{watchlistErrorMessage}</p>}

        {!currentUser ? (
          <p className="empty-watchlist">Please log in to use your personal watchlist.</p>
        ) : watchlist.length === 0 ? (
          <p className="empty-watchlist">Your watchlist is empty. Add a stock symbol to start comparing recommendations.</p>
        ) : (
          <div className="watchlist-items">
            {watchlist.map((symbol) => (
              <div className="watchlist-item" key={symbol}>
                <strong>{symbol}</strong>
                <div className="watchlist-actions">
                  <button type="button" onClick={() => handleAnalyzeFromFeature(symbol)} disabled={isLoading}>
                    Analyze
                  </button>
                  <button
                    className="remove-button"
                    type="button"
                    onClick={() => handleRemoveFromWatchlist(symbol)}
                    disabled={isWatchlistLoading}
                  >
                    Remove
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>

      <section className="recommendations-panel" aria-label="Watchlist recommendations">
        <div className="recommendations-header">
          <div>
            <h2>Watchlist Recommendations</h2>
            <p>Educational screener results sorted by score from highest to lowest.</p>
          </div>
          <button
            className="analyze-button"
            type="button"
            disabled={!currentUser || isRecommendationsLoading}
            onClick={loadRecommendations}
          >
            {isRecommendationsLoading ? "Refreshing..." : "Refresh Recommendations"}
          </button>
        </div>

        {isRecommendationsLoading && <p className="status-message">Refreshing recommendations...</p>}
        {recommendationsErrorMessage && <p className="error-message">{recommendationsErrorMessage}</p>}
        {!currentUser && (
          <p className="empty-watchlist">Please log in to use your personal watchlist.</p>
        )}
        {currentUser && !isRecommendationsLoading && recommendations.length === 0 && (
          <p className="empty-watchlist">Add symbols to your watchlist, then refresh recommendations.</p>
        )}

        {recommendations.length > 0 && (
          <div className="recommendation-groups">
            {recommendationGroups.map((group) => (
              <article className="recommendation-group" key={group.title}>
                <div className="recommendation-group-header">
                  <h3>{group.title}</h3>
                  <span>{group.items.length}</span>
                </div>
                <p>{group.description}</p>

                {group.items.length === 0 ? (
                  <p className="empty-group">No stocks in this group.</p>
                ) : (
                  <div className="recommendation-items">
                    {group.items.map((item) => (
                      <div className="recommendation-item" key={`${group.title}-${item.symbol}`}>
                        <div className="recommendation-topline">
                          <strong>{item.symbol}</strong>
                          <span className="score-badge">{item.score ?? 0}</span>
                        </div>
                        {item.error ? (
                          <p className="recommendation-error">{item.error}</p>
                        ) : (
                          <>
                            <div className="recommendation-meta">
                              <span>{formatNumber(item.currentPrice, { prefix: "$" })}</span>
                              <span className={`signal-badge ${item.signal?.toLowerCase() ?? "hold"}`}>{item.signal}</span>
                              <span className={`risk-badge ${item.riskLevel?.toLowerCase() ?? "medium"}`}>{item.riskLevel}</span>
                              <span>{item.trendDirection}</span>
                            </div>
                            <p>{item.signalExplanation}</p>
                          </>
                        )}
                        <button type="button" onClick={() => handleAnalyzeFromFeature(item.symbol)} disabled={isLoading}>
                          Analyze
                        </button>
                      </div>
                    ))}
                  </div>
                )}
              </article>
            ))}
          </div>
        )}
      </section>

      <section className="portfolio-panel" aria-label="Portfolio tracker">
        <div className="portfolio-header">
          <div>
            <h2>My Portfolio</h2>
            <p>{currentUser ? "Track your holdings, value, and profit/loss." : "Please log in to track your portfolio."}</p>
          </div>
          <button className="text-button" type="button" onClick={() => loadPortfolio()} disabled={!currentUser || isPortfolioLoading}>
            Refresh
          </button>
        </div>

        {!currentUser ? (
          <p className="empty-watchlist">Please log in to track your portfolio.</p>
        ) : (
          <>
            <form className="portfolio-form" onSubmit={handlePortfolioSubmit}>
              <div>
                <label htmlFor="portfolio-symbol">Stock symbol</label>
                <input
                  id="portfolio-symbol"
                  name="symbol"
                  value={portfolioForm.symbol}
                  onChange={handlePortfolioInputChange}
                  placeholder="AAPL"
                  autoComplete="off"
                />
              </div>
              <div>
                <label htmlFor="portfolio-quantity">Quantity</label>
                <input
                  id="portfolio-quantity"
                  name="quantity"
                  type="number"
                  min="0"
                  step="0.0001"
                  value={portfolioForm.quantity}
                  onChange={handlePortfolioInputChange}
                  placeholder="10"
                />
              </div>
              <div>
                <label htmlFor="portfolio-buy-price">Buy price</label>
                <input
                  id="portfolio-buy-price"
                  name="buyPrice"
                  type="number"
                  min="0"
                  step="0.0001"
                  value={portfolioForm.buyPrice}
                  onChange={handlePortfolioInputChange}
                  placeholder="150"
                />
              </div>
              <button className="analyze-button" type="submit" disabled={isPortfolioLoading}>
                {isPortfolioLoading ? "Updating..." : "Add / Update Holding"}
              </button>
            </form>

            {isPortfolioLoading && <p className="status-message">{refreshMode ? "Refreshing portfolio..." : "Updating portfolio..."}</p>}
            {portfolioMessage && <p className="watchlist-message">{portfolioMessage}</p>}
            {portfolioErrorMessage && <p className="error-message">{portfolioErrorMessage}</p>}

            <div className="portfolio-summary-grid">
              <article className="portfolio-summary-card">
                <p>Total Invested</p>
                <strong>{formatNumber(portfolioSummary.totalInvested, { prefix: "$" })}</strong>
              </article>
              <article className="portfolio-summary-card">
                <p>Current Value</p>
                <strong>{formatNumber(portfolioSummary.totalCurrentValue, { prefix: "$" })}</strong>
              </article>
              <article className={`portfolio-summary-card ${getProfitClass(portfolioSummary.totalProfitLoss)}`}>
                <p>Total Profit/Loss</p>
                <strong>{formatNumber(portfolioSummary.totalProfitLoss, { prefix: "$" })}</strong>
              </article>
              <article className={`portfolio-summary-card ${getProfitClass(portfolioSummary.totalProfitLossPercent)}`}>
                <p>Total Profit/Loss %</p>
                <strong>{formatNumber(portfolioSummary.totalProfitLossPercent, { suffix: "%" })}</strong>
              </article>
            </div>

            {portfolioSummary.holdings.length === 0 ? (
              <p className="empty-watchlist">Your portfolio is empty. Add a holding to start tracking performance.</p>
            ) : (
              <div className="portfolio-holdings">
                {portfolioSummary.holdings.map((holding) => (
                  <article className="portfolio-holding" key={holding.symbol}>
                    <div className="portfolio-holding-top">
                      <strong>{holding.symbol}</strong>
                      <div className="recommendation-meta">
                        <span className={`signal-badge ${holding.signal?.toLowerCase() ?? "hold"}`}>{holding.signal}</span>
                        <span className={`risk-badge ${holding.riskLevel?.toLowerCase() ?? "medium"}`}>{holding.riskLevel}</span>
                      </div>
                    </div>
                    <div className="portfolio-values">
                      <span>Quantity <strong>{formatNumber(holding.quantity)}</strong></span>
                      <span>Buy Price <strong>{formatNumber(holding.buyPrice, { prefix: "$" })}</strong></span>
                      <span>Current Price <strong>{formatNumber(holding.currentPrice, { prefix: "$" })}</strong></span>
                      <span>Invested <strong>{formatNumber(holding.investedAmount, { prefix: "$" })}</strong></span>
                      <span>Current Value <strong>{formatNumber(holding.currentValue, { prefix: "$" })}</strong></span>
                      <span className={getProfitClass(holding.profitLoss)}>
                        Profit/Loss <strong>{formatNumber(holding.profitLoss, { prefix: "$" })}</strong>
                      </span>
                      <span className={getProfitClass(holding.profitLossPercent)}>
                        Profit/Loss % <strong>{formatNumber(holding.profitLossPercent, { suffix: "%" })}</strong>
                      </span>
                    </div>
                    <div className="holding-actions">
                      <button type="button" onClick={() => handleAnalyzeFromFeature(holding.symbol)} disabled={isLoading}>
                        Analyze
                      </button>
                      <button
                        className="remove-button"
                        type="button"
                        onClick={() => handleRemovePortfolioHolding(holding.symbol)}
                        disabled={isPortfolioLoading}
                      >
                        Remove
                      </button>
                    </div>
                  </article>
                ))}
              </div>
            )}
          </>
        )}
      </section>

      <section className="dashboard" aria-label="Analysis dashboard" ref={analysisSectionRef} tabIndex="-1">
        <div className="summary-row">
          <article className="summary-card">
            <p className="stock-symbol">{analysis.symbol}</p>
            <div className="price-line">
              <strong>{formatNumber(analysis.currentPrice, { prefix: "$" })}</strong>
              <span className="trend-badge">{analysis.trendDirection}</span>
            </div>
            <p className="summary-text">{analysis.analysisSummary}</p>
          </article>

          <article className={`signal-card ${analysis.signal?.toLowerCase() ?? "hold"}`}>
            <div>
              <p className="signal-label">Signal</p>
              <span className={`signal-badge ${analysis.signal?.toLowerCase() ?? "hold"}`}>{analysis.signal}</span>
            </div>
            <div>
              <p className="risk-label">Risk Level</p>
              <span className={`risk-badge ${analysis.riskLevel?.toLowerCase() ?? "medium"}`}>{analysis.riskLevel}</span>
            </div>
          </article>
        </div>

        <div className="metric-grid">
          <article className="metric-card">
            <p>Current Price</p>
            <strong>{formatNumber(analysis.currentPrice, { prefix: "$" })}</strong>
            <span>Latest analyzed price</span>
          </article>

          {metrics.map((metric) => (
            <article className="metric-card" key={metric.key}>
              <p>{metric.label}</p>
              <strong>
                {formatNumber(analysis[metric.key], {
                  prefix: metric.prefix,
                  suffix: metric.suffix,
                })}
              </strong>
              <span>{metric.helper}</span>
            </article>
          ))}
        </div>

        <div className="detail-grid">
          <article className="explanation-card">
            <h2>Signal Explanation</h2>
            <p>{analysis.signalExplanation}</p>
          </article>

          <article className="explanation-card disclaimer">
            <h2>Disclaimer</h2>
            <p>{analysis.disclaimer}</p>
          </article>
        </div>

        <article className="market-phase-card">
          <div className="market-phase-header">
            <div>
              <h2>Market Phase</h2>
              <p>Bull/bear phase view for {analysis.symbol}</p>
            </div>
            <button
              className="text-button"
              type="button"
              onClick={handleRefreshMarketPhase}
              disabled={isMarketPhaseLoading}
            >
              {isMarketPhaseLoading ? "Refreshing..." : "Refresh Phase"}
            </button>
          </div>

          {isMarketPhaseLoading && <p className="status-message">Analyzing bull and bear conditions...</p>}
          {marketPhaseErrorMessage && <p className="chart-error">{marketPhaseErrorMessage}</p>}

          {!marketPhaseErrorMessage && marketPhase ? (
            <>
              <div className="phase-hero">
                <div className={`phase-icon ${marketPhase.marketPhase?.toLowerCase() ?? "sideways"}`}>
                  {marketPhase.marketPhase?.includes("BEAR") ? "Bear" : marketPhase.marketPhase === "HIGH_VOLATILITY" ? "Risk" : "Bull"}
                </div>
                <div>
                  <span className="stock-symbol">{marketPhase.symbol}</span>
                  <h3>{marketPhase.phaseLabel ?? marketPhase.marketPhase}</h3>
                  <p>{marketPhase.explanation}</p>
                </div>
              </div>

              <div className="phase-score-grid">
                <span>Phase Score <strong>{formatNumber(marketPhase.phaseScore)}</strong></span>
                <span>Bullish Score <strong>{formatNumber(marketPhase.bullishScore)}</strong></span>
                <span>Bearish Score <strong>{formatNumber(marketPhase.bearishScore)}</strong></span>
                <span>200-Day MA <strong>{formatNumber(marketPhase.movingAverage200, { prefix: "$" })}</strong></span>
              </div>

              <div className="phase-factor-grid">
                <article>
                  <h4>Key Bullish Factors</h4>
                  {(marketPhase.keyBullishFactors ?? []).length === 0 ? (
                    <p>No strong bullish factors found.</p>
                  ) : (
                    <ul>
                      {marketPhase.keyBullishFactors.map((factor) => (
                        <li key={factor}>{factor}</li>
                      ))}
                    </ul>
                  )}
                </article>
                <article>
                  <h4>Key Bearish Factors</h4>
                  {(marketPhase.keyBearishFactors ?? []).length === 0 ? (
                    <p>No strong bearish factors found.</p>
                  ) : (
                    <ul>
                      {marketPhase.keyBearishFactors.map((factor) => (
                        <li key={factor}>{factor}</li>
                      ))}
                    </ul>
                  )}
                </article>
              </div>

              <p className="panel-disclaimer">{marketPhase.disclaimer}</p>
            </>
          ) : (
            !isMarketPhaseLoading && !marketPhaseErrorMessage && (
              <p className="empty-watchlist">Analyze a stock to load bull/bear market phase.</p>
            )
          )}
        </article>

        <article className="summary-ai-card">
          <div className="summary-ai-header">
            <div>
              <h2>AI Stock Summary</h2>
              <p>Backend-generated explanation combining technical analysis and news sentiment.</p>
            </div>
            <button
              className="text-button"
              type="button"
              onClick={handleRefreshStockSummary}
              disabled={isSummaryLoading}
            >
              {isSummaryLoading ? "Refreshing..." : "Refresh Summary"}
            </button>
          </div>

          {isSummaryLoading && <p className="status-message">Generating stock summary...</p>}
          {summaryErrorMessage && <p className="chart-error">{summaryErrorMessage}</p>}

          {!summaryErrorMessage && stockSummary ? (
            <>
              <div className="summary-ai-title">
                <h3>{stockSummary.summaryTitle}</h3>
                <div className="summary-ai-badges">
                  <span className={`signal-badge ${stockSummary.signal?.toLowerCase() ?? "hold"}`}>
                    {stockSummary.signal}
                  </span>
                  <span className={`risk-badge ${stockSummary.riskLevel?.toLowerCase() ?? "medium"}`}>
                    {stockSummary.riskLevel}
                  </span>
                  <span className={`sentiment-badge ${stockSummary.overallSentiment?.toLowerCase() ?? "neutral"}`}>
                    {stockSummary.overallSentiment}
                  </span>
                </div>
              </div>

              <p className="summary-ai-overall">{stockSummary.overallSummary}</p>

              <div className="summary-ai-grid">
                <article>
                  <h4>Technical View</h4>
                  <p>{stockSummary.technicalSummary}</p>
                </article>
                <article>
                  <h4>Risk View</h4>
                  <p>{stockSummary.riskSummary}</p>
                </article>
                <article>
                  <h4>News View</h4>
                  <p>{stockSummary.newsSummary}</p>
                </article>
                <article>
                  <h4>Action View</h4>
                  <p>{stockSummary.actionSummary}</p>
                </article>
              </div>

              <div className="summary-ai-lists">
                <article>
                  <h4>Key Strengths</h4>
                  <ul>
                    {(stockSummary.keyStrengths ?? []).map((strength) => (
                      <li key={strength}>{strength}</li>
                    ))}
                  </ul>
                </article>
                <article>
                  <h4>Key Risks</h4>
                  <ul>
                    {(stockSummary.keyRisks ?? []).map((risk) => (
                      <li key={risk}>{risk}</li>
                    ))}
                  </ul>
                </article>
              </div>

              <p className="panel-disclaimer">{stockSummary.disclaimer}</p>
            </>
          ) : (
            !isSummaryLoading && !summaryErrorMessage && (
              <p className="empty-watchlist">Analyze a stock to generate a summary.</p>
            )
          )}
        </article>

        <article className="fundamentals-card">
          <div className="fundamentals-header">
            <div>
              <h2>Company Fundamentals</h2>
              <p>Business and valuation metrics for {analysis.symbol}</p>
            </div>
            <button
              className="text-button"
              type="button"
              onClick={handleRefreshFundamentals}
              disabled={isFundamentalsLoading}
            >
              {isFundamentalsLoading ? "Refreshing..." : "Refresh Fundamentals"}
            </button>
          </div>

          {isFundamentalsLoading && <p className="status-message">Loading company fundamentals...</p>}
          {fundamentalsErrorMessage && <p className="chart-error">{fundamentalsErrorMessage}</p>}

          {!fundamentalsErrorMessage && companyFundamentals ? (
            <>
              <div className="fundamentals-company">
                <div>
                  <p className="stock-symbol">{companyFundamentals.symbol}</p>
                  <h3>{companyFundamentals.companyName ?? "Company name unavailable"}</h3>
                  <p>{companyFundamentals.description ?? "Company description is unavailable."}</p>
                </div>
                <div className="fundamentals-tags">
                  <span>{companyFundamentals.exchange ?? "N/A"}</span>
                  <span>{companyFundamentals.sector ?? "N/A"}</span>
                  <span>{companyFundamentals.country ?? "N/A"}</span>
                </div>
              </div>

              <div className="fundamentals-info-grid">
                <span>Industry <strong>{companyFundamentals.industry ?? "N/A"}</strong></span>
                <span>Currency <strong>{companyFundamentals.currency ?? "N/A"}</strong></span>
                <span>Market Cap <strong>{formatCurrencyCompact(companyFundamentals.marketCapitalization)}</strong></span>
                <span>Shares Outstanding <strong>{formatCompactNumber(companyFundamentals.sharesOutstanding)}</strong></span>
              </div>

              <div className="fundamentals-section-grid">
                <article>
                  <h4>Valuation</h4>
                  <div className="fundamentals-metrics">
                    <span>PE Ratio <strong>{formatNumber(companyFundamentals.peRatio)}</strong></span>
                    <span>Forward PE <strong>{formatNumber(companyFundamentals.forwardPE)}</strong></span>
                    <span>PEG Ratio <strong>{formatNumber(companyFundamentals.pegRatio)}</strong></span>
                    <span>Price to Sales <strong>{formatNumber(companyFundamentals.priceToSalesRatioTTM)}</strong></span>
                    <span>Price to Book <strong>{formatNumber(companyFundamentals.priceToBookRatio)}</strong></span>
                    <span>EV to EBITDA <strong>{formatNumber(companyFundamentals.evToEbitda)}</strong></span>
                  </div>
                </article>

                <article>
                  <h4>Profitability</h4>
                  <div className="fundamentals-metrics">
                    <span>EPS <strong>{formatNumber(companyFundamentals.eps, { prefix: "$" })}</strong></span>
                    <span>Profit Margin <strong>{formatPercent(companyFundamentals.profitMargin)}</strong></span>
                    <span>Operating Margin <strong>{formatPercent(companyFundamentals.operatingMarginTTM)}</strong></span>
                    <span>Return on Assets <strong>{formatPercent(companyFundamentals.returnOnAssetsTTM)}</strong></span>
                    <span>Return on Equity <strong>{formatPercent(companyFundamentals.returnOnEquityTTM)}</strong></span>
                    <span>Book Value <strong>{formatNumber(companyFundamentals.bookValue, { prefix: "$" })}</strong></span>
                  </div>
                </article>

                <article>
                  <h4>Growth</h4>
                  <div className="fundamentals-metrics">
                    <span>Revenue TTM <strong>{formatCurrencyCompact(companyFundamentals.revenueTTM)}</strong></span>
                    <span>Gross Profit TTM <strong>{formatCurrencyCompact(companyFundamentals.grossProfitTTM)}</strong></span>
                    <span>Revenue / Share <strong>{formatNumber(companyFundamentals.revenuePerShareTTM, { prefix: "$" })}</strong></span>
                    <span>Earnings Growth YOY <strong>{formatPercent(companyFundamentals.quarterlyEarningsGrowthYOY)}</strong></span>
                    <span>Revenue Growth YOY <strong>{formatPercent(companyFundamentals.quarterlyRevenueGrowthYOY)}</strong></span>
                    <span>EV to Revenue <strong>{formatNumber(companyFundamentals.evToRevenue)}</strong></span>
                  </div>
                </article>

                <article>
                  <h4>Stock Statistics</h4>
                  <div className="fundamentals-metrics">
                    <span>Beta <strong>{formatNumber(companyFundamentals.beta)}</strong></span>
                    <span>52-Week High <strong>{formatNumber(companyFundamentals.fiftyTwoWeekHigh, { prefix: "$" })}</strong></span>
                    <span>52-Week Low <strong>{formatNumber(companyFundamentals.fiftyTwoWeekLow, { prefix: "$" })}</strong></span>
                    <span>50-Day MA <strong>{formatNumber(companyFundamentals.movingAverage50Day, { prefix: "$" })}</strong></span>
                    <span>200-Day MA <strong>{formatNumber(companyFundamentals.movingAverage200Day, { prefix: "$" })}</strong></span>
                    <span>Analyst Target <strong>{formatNumber(companyFundamentals.analystTargetPrice, { prefix: "$" })}</strong></span>
                  </div>
                </article>

                <article>
                  <h4>Dividend</h4>
                  <div className="fundamentals-metrics">
                    <span>Dividend / Share <strong>{formatNumber(companyFundamentals.dividendPerShare, { prefix: "$" })}</strong></span>
                    <span>Dividend Yield <strong>{formatPercent(companyFundamentals.dividendYield)}</strong></span>
                    <span>Trailing PE <strong>{formatNumber(companyFundamentals.trailingPE)}</strong></span>
                  </div>
                </article>
              </div>

              <p className="panel-disclaimer">{companyFundamentals.disclaimer}</p>
            </>
          ) : (
            !isFundamentalsLoading && !fundamentalsErrorMessage && (
              <p className="empty-watchlist">Analyze a stock to load company fundamentals.</p>
            )
          )}
        </article>

        <article className="chart-card" ref={chartReportRef}>
          <div className="chart-header">
            <div>
              <h2>Historical Closing Price</h2>
              <p>{analysis.symbol} close price trend over the latest 100 trading days</p>
            </div>
          </div>
          {chartErrorMessage ? (
            <p className="chart-error">{chartErrorMessage}</p>
          ) : (
            <div className="chart-wrap">
              <ResponsiveContainer width="100%" height={320}>
                <LineChart data={chartData} margin={{ top: 14, right: 24, bottom: 6, left: 0 }}>
                  <CartesianGrid stroke="#e2e8f0" strokeDasharray="4 4" />
                  <XAxis
                    dataKey="date"
                    minTickGap={28}
                    tick={{ fill: "#64748b", fontSize: 12 }}
                    tickLine={false}
                  />
                  <YAxis
                    domain={["dataMin", "dataMax"]}
                    tickFormatter={(value) => `$${Number(value).toFixed(0)}`}
                    tick={{ fill: "#64748b", fontSize: 12 }}
                    tickLine={false}
                    width={58}
                  />
                  <Tooltip
                    formatter={(value) => [`$${Number(value).toFixed(2)}`, "Close"]}
                    labelFormatter={(label) => `Date: ${label}`}
                  />
                  <Line
                    type="monotone"
                    dataKey="closePrice"
                    stroke="#176b87"
                    strokeWidth={3}
                    dot={false}
                    activeDot={{ r: 5 }}
                  />
                </LineChart>
              </ResponsiveContainer>
            </div>
          )}
        </article>

        <article className="news-card">
          <div className="news-header">
            <div>
              <h2>News Sentiment</h2>
              <p>Recent market news tone for {analysis.symbol}</p>
            </div>
            <button
              className="text-button"
              type="button"
              onClick={handleRefreshNewsSentiment}
              disabled={isNewsLoading}
            >
              {isNewsLoading ? "Refreshing..." : "Refresh News Sentiment"}
            </button>
          </div>

          {isNewsLoading && <p className="status-message">Loading news sentiment...</p>}
          {newsErrorMessage && <p className="chart-error">{newsErrorMessage}</p>}

          {!newsErrorMessage && newsSentiment ? (
            <>
              <div className="news-summary-grid">
                <span>
                  Overall
                  <strong className={`sentiment-badge ${newsSentiment.overallSentiment?.toLowerCase() ?? "neutral"}`}>
                    {newsSentiment.overallSentiment}
                  </strong>
                </span>
                <span>Score <strong>{formatNumber(newsSentiment.overallSentimentScore)}</strong></span>
                <span>Positive <strong>{newsSentiment.positiveCount}</strong></span>
                <span>Neutral <strong>{newsSentiment.neutralCount}</strong></span>
                <span>Negative <strong>{newsSentiment.negativeCount}</strong></span>
                <span>Articles <strong>{newsSentiment.articleCount}</strong></span>
              </div>

              <p className="news-summary">{newsSentiment.sentimentSummary}</p>

              {Array.isArray(newsSentiment.articles) && newsSentiment.articles.length > 0 ? (
                <div className="news-articles">
                  {newsSentiment.articles.map((article, index) => (
                    <article className="news-article-card" key={`${article.title}-${index}`}>
                      <div className="news-article-topline">
                        <span className={`sentiment-badge ${article.sentimentLabel?.toLowerCase() ?? "neutral"}`}>
                          {article.sentimentLabel}
                        </span>
                        <span>{article.source}</span>
                        <span>{article.publishedAt || "Recent"}</span>
                      </div>
                      <h3>{article.title}</h3>
                      <p>{article.summary}</p>
                      <div className="news-article-footer">
                        <span>Score {formatNumber(article.sentimentScore)}</span>
                        {article.url && (
                          <a href={article.url} target="_blank" rel="noreferrer">
                            Read article
                          </a>
                        )}
                      </div>
                    </article>
                  ))}
                </div>
              ) : (
                <p className="empty-watchlist">No recent news found for this stock.</p>
              )}

              <p className="panel-disclaimer">{newsSentiment.disclaimer}</p>
            </>
          ) : (
            !isNewsLoading && !newsErrorMessage && (
              <p className="empty-watchlist">Analyze a stock to load recent news sentiment.</p>
            )
          )}
        </article>
      </section>

      <section className="report-panel page-panel" aria-label="Reports">
        <div className="report-card">
          <div>
            <p className="topbar-kicker">PDF report</p>
            <h2>Export Stock Analysis Report</h2>
            <p>
              Create a clean report for {analysis?.symbol ?? "the selected stock"} with technical indicators,
              AI summary, news sentiment, fundamentals, chart context, and the educational disclaimer.
            </p>
          </div>
          <button
            className="analyze-button"
            type="button"
            disabled={!analysis?.symbol || isPdfGenerating}
            onClick={handleExportPdfReport}
          >
            {isPdfGenerating ? "Generating..." : "Export Report as PDF"}
          </button>
        </div>
        {pdfErrorMessage && <p className="error-message">{pdfErrorMessage}</p>}
        {isPdfGenerating && <p className="status-message">Generating report...</p>}
      </section>

      <section className="settings-panel page-panel" aria-label="Account settings">
        <div className="settings-grid">
          <article>
            <p className="topbar-kicker">Account</p>
            <h2>{currentUser.name}</h2>
            <p>{currentUser.email}</p>
            <button className="text-button" type="button" onClick={handleLogout}>
              Logout
            </button>
          </article>
          <article>
            <p className="topbar-kicker">App status</p>
            <h2>StockSense AI MVP</h2>
            <p>
              Public analysis remains available through the stock endpoints. Watchlist, recommendations, and
              portfolio data are linked to your logged-in account.
            </p>
          </article>
        </div>
      </section>

      <section className="education-panel" aria-label="How to read this analysis">
        <div className="education-header">
          <h2>How to Read This Analysis</h2>
          <p>Use these notes to understand what each dashboard value means before comparing stocks.</p>
        </div>

        <div className="education-grid">
          {explanationItems.map((item) => (
            <article className="education-card" key={item.title}>
              <h3>{item.title}</h3>
              <p>{item.text}</p>
            </article>
          ))}
        </div>

        <div className="signal-guide">
          <h3>Signal Guide</h3>
          <div className="signal-guide-grid">
            {signalGuideItems.map((item) => (
              <article className="signal-guide-card" key={item.signal}>
                <span className={`signal-badge ${item.signal.toLowerCase()}`}>{item.signal}</span>
                <p>{item.text}</p>
              </article>
            ))}
          </div>
        </div>
      </section>

      <footer className="app-footer">
        StockSense AI provides educational analysis only and is not financial advice.
      </footer>
      </div>
    </main>
  );
}

export default App;
