package com.crio.warmup.stock.portfolio;

import com.crio.warmup.stock.dto.AnnualizedReturn;
import com.crio.warmup.stock.dto.Candle;
import com.crio.warmup.stock.dto.PortfolioTrade;
import com.crio.warmup.stock.dto.TiingoCandle;
import com.crio.warmup.stock.quotes.StockQuotesService;
import com.fasterxml.jackson.core.JsonProcessingException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

public class PortfolioManagerImpl implements PortfolioManager {

  private final RestTemplate restTemplate;
  private final StockQuotesService stockQuotesService;

  // Caution: Do not delete or modify the constructor, or else your build will break!
  // This is absolutely necessary for backward compatibility
  protected PortfolioManagerImpl(RestTemplate restTemplate) {
    this.restTemplate = restTemplate;
    this.stockQuotesService = null;
  }

  // New constructor with StockQuotesService
  protected PortfolioManagerImpl(StockQuotesService stockQuotesService) {
    this.restTemplate = null;
    this.stockQuotesService = stockQuotesService;
  }

  @Override
  public List<AnnualizedReturn> calculateAnnualizedReturn(List<PortfolioTrade> trades,
      LocalDate endDate) {

    List<AnnualizedReturn> results = new ArrayList<>();

    // Parallel execution with ExecutorService
    ExecutorService executor = Executors.newFixedThreadPool(5);
    List<Callable<AnnualizedReturn>> tasks = new ArrayList<>();

    for (PortfolioTrade trade : trades) {
      tasks.add(() -> {
        List<Candle> candles = fetchCandles(trade, endDate);
        double buyPrice = candles.get(0).getOpen();
        double sellPrice = candles.get(candles.size() - 1).getClose();
        return calculateAnnualizedReturns(trade, endDate, buyPrice, sellPrice);
      });
    }

    try {
      List<Future<AnnualizedReturn>> futures = executor.invokeAll(tasks);
      for (Future<AnnualizedReturn> future : futures) {
        results.add(future.get());
      }
    } catch (InterruptedException | ExecutionException e) {
      throw new RuntimeException("Error calculating annualized returns", e);
    } finally {
      executor.shutdown();
    }

    return results.stream()
        .sorted(getComparator())
        .collect(Collectors.toList());
  }

  private List<Candle> fetchCandles(PortfolioTrade trade, LocalDate endDate) {
    try {
      List<Candle> candles = getStockQuote(trade.getSymbol(), trade.getPurchaseDate(), endDate);
      if (candles == null || candles.isEmpty()) {
        throw new RuntimeException("No data for " + trade.getSymbol());
      }
      return candles;
    } catch (Exception e) {
      throw new RuntimeException("Error fetching data for " + trade.getSymbol(), e);
    }
  }

  private AnnualizedReturn calculateAnnualizedReturns(PortfolioTrade trade, LocalDate endDate,
      double buyPrice, double sellPrice) {
    double totalReturn = (sellPrice - buyPrice) / buyPrice;
    long days = ChronoUnit.DAYS.between(trade.getPurchaseDate(), endDate);
    double years = days / 365.0;
    if (years <= 0) {
      years = 1.0 / 365.0;
    }
    double annualizedReturn = Math.pow(1 + totalReturn, 1 / years) - 1;
    return new AnnualizedReturn(trade.getSymbol(), annualizedReturn, totalReturn);
  }

  // ✅ Kept for backward compatibility (RestTemplate usage)
  public List<Candle> getStockQuote(String symbol, LocalDate from, LocalDate to)
      throws JsonProcessingException {
    if (stockQuotesService != null) {
      return stockQuotesService.getStockQuote(symbol, from, to);
    }

    String url = buildUri(symbol, from, to);
    try {
      TiingoCandle[] response = restTemplate.getForObject(url, TiingoCandle[].class);
      return response == null ? new ArrayList<>() : Arrays.asList(response);
    } catch (RestClientException e) {
      throw new RuntimeException("Error fetching data from Tiingo for " + symbol, e);
    }
  }

  protected String buildUri(String symbol, LocalDate startDate, LocalDate endDate) {
    String token = "59c598f252f2d74299032a5d08ab67b2f4f9f36a"; // replace with your Tiingo token
    return String.format(
        "https://api.tiingo.com/tiingo/daily/%s/prices?startDate=%s&endDate=%s&token=%s", symbol,
        startDate, endDate, token);
  }

  private Comparator<AnnualizedReturn> getComparator() {
    return Comparator.comparing(AnnualizedReturn::getAnnualizedReturn).reversed();
  }
}
