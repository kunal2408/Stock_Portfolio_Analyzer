package com.crio.warmup.stock;

import com.crio.warmup.stock.dto.*;
import com.crio.warmup.stock.log.UncaughtExceptionHandler;
import com.crio.warmup.stock.portfolio.PortfolioManager;
import com.crio.warmup.stock.portfolio.PortfolioManagerFactory;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import org.apache.logging.log4j.ThreadContext;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

public class PortfolioManagerApplication {

  // Module 1
  public static List<String> mainReadFile(String[] args) throws IOException, URISyntaxException {
    List<PortfolioTrade> trades = readTradesFromJson(args[0]);
    return extractSymbols(trades);
  }

  public static List<PortfolioTrade> readTradesFromJson(String filename)
      throws IOException, URISyntaxException {
    File tradesFile = resolveFileFromResources(filename);
    ObjectMapper objectMapper = getObjectMapper();
    PortfolioTrade[] trades = objectMapper.readValue(tradesFile, PortfolioTrade[].class);
    return Arrays.asList(trades);
  }

  private static List<String> extractSymbols(List<PortfolioTrade> trades) {
    return trades.stream().map(PortfolioTrade::getSymbol).collect(Collectors.toList());
  }

  private static File resolveFileFromResources(String filename) throws URISyntaxException {
    return Paths.get(
            Thread.currentThread().getContextClassLoader().getResource(filename).toURI())
        .toFile();
  }

  private static ObjectMapper getObjectMapper() {
    ObjectMapper objectMapper = new ObjectMapper();
    objectMapper.registerModule(new JavaTimeModule());
    return objectMapper;
  }

  private static void printJsonObject(Object object) throws IOException {
    ObjectMapper mapper = new ObjectMapper();
    System.out.println(mapper.writeValueAsString(object));
  }

  // ---------- Token helper ----------
  public static String getToken() {
    return "59c598f252f2d74299032a5d08ab67b2f4f9f36a"; // replace with your Tiingo token
  }

  // ---------- Module 2 / 3 - Reusable helpers ----------
  public static String prepareUrl(PortfolioTrade trade, LocalDate endDate, String token) {
    return String.format(
        "https://api.tiingo.com/tiingo/daily/%s/prices?startDate=%s&endDate=%s&token=%s",
        trade.getSymbol(), trade.getPurchaseDate(), endDate, token);
  }

  public static List<Candle> fetchCandles(PortfolioTrade trade, LocalDate endDate, String token) {
    String url = prepareUrl(trade, endDate, token);
    RestTemplate restTemplate = new RestTemplate();

    for (int attempt = 0; attempt < 2; attempt++) { // retry max 2 times
      try {
        if (attempt > 0) {
          Thread.sleep(500); // wait 0.5 seconds before retry
        }

        TiingoCandle[] response = restTemplate.getForObject(url, TiingoCandle[].class);
        if (response == null || response.length == 0) {
          return Collections.emptyList();
        }
        return Arrays.asList(response);

      } catch (HttpClientErrorException.TooManyRequests e) {
        if (attempt == 0) {
          continue; // retry after sleep
        } else {
          throw new RuntimeException("Rate limit exceeded for " + trade.getSymbol(), e);
        }
      } catch (RestClientException e) {
        throw new RuntimeException("API error for " + trade.getSymbol(), e);
      } catch (Exception e) {
        throw new RuntimeException("Error fetching candles for " + trade.getSymbol(), e);
      }
    }

    return Collections.emptyList(); // unreachable
  }

  static Double getOpeningPriceOnStartDate(List<Candle> candles) {
    if (candles == null || candles.isEmpty()) {
      return null;
    }
    return candles.get(0).getOpen();
  }

  public static Double getClosingPriceOnEndDate(List<Candle> candles) {
    if (candles == null || candles.isEmpty()) {
      return null;
    }
    return candles.get(candles.size() - 1).getClose();
  }

  // ---------- Module 3 - Annualized returns ----------
  public static AnnualizedReturn calculateAnnualizedReturns(
      LocalDate endDate, PortfolioTrade trade, Double buyPrice, Double sellPrice) {

    if (buyPrice == null || sellPrice == null) {
      throw new RuntimeException("Buy or sell price is null for " + trade.getSymbol());
    }

    double totalReturn = (sellPrice - buyPrice) / buyPrice;
    long daysBetween = ChronoUnit.DAYS.between(trade.getPurchaseDate(), endDate);
    double years = daysBetween / 365.0;
    if (years <= 0) {
      years = 1.0 / 365.0; // avoid division by zero
    }

    double annualizedReturn = Math.pow(1 + totalReturn, 1.0 / years) - 1;
    return new AnnualizedReturn(trade.getSymbol(), annualizedReturn, totalReturn);
  }

  public static List<AnnualizedReturn> mainCalculateSingleReturn(String[] args)
      throws IOException, URISyntaxException {
    String filename = args[0];
    LocalDate endDate = LocalDate.parse(args[1]);
    String token = getToken();

    List<PortfolioTrade> trades = readTradesFromJson(filename);
    List<AnnualizedReturn> results = new ArrayList<>();

    for (PortfolioTrade trade : trades) {
      List<Candle> candles = fetchCandles(trade, endDate, token);
      Double buyPrice = getOpeningPriceOnStartDate(candles);
      Double sellPrice = getClosingPriceOnEndDate(candles);
      AnnualizedReturn ar = calculateAnnualizedReturns(endDate, trade, buyPrice, sellPrice);
      results.add(ar);
    }

    results.sort(Comparator.comparingDouble(AnnualizedReturn::getAnnualizedReturn).reversed());
    return results;
  }

  // ---------- Legacy / Module 2 ----------
  public static List<String> mainReadQuotes(String[] args)
      throws IOException, URISyntaxException {
    String filename = args[0];
    LocalDate endDate = LocalDate.parse(args[1]);

    List<PortfolioTrade> trades = readTradesFromJson(filename);
    if (trades.isEmpty()) {
      return Collections.emptyList();
    }

    String token = getToken();
    List<TotalReturnsDto> returns = new ArrayList<>();
    for (PortfolioTrade trade : trades) {
      List<Candle> candles = fetchCandles(trade, endDate, token);
      if (candles.isEmpty()) {
        throw new RuntimeException("No data for " + trade.getSymbol());
      }
      Double closingPrice = getClosingPriceOnEndDate(candles);
      returns.add(new TotalReturnsDto(trade.getSymbol(), closingPrice));
    }

    return returns.stream()
        .sorted(
            Comparator.comparingDouble(TotalReturnsDto::getClosingPrice)
                .thenComparing(TotalReturnsDto::getSymbol))
        .map(TotalReturnsDto::getSymbol)
        .collect(Collectors.toList());
  }

  // ---------- Debug ----------
  public static List<String> debugOutputs() {
    return Arrays.asList(
        "trades.json",
        "/home/crio-user/workspace/qmoney/assessments/trades.json",
        "com.fasterxml.jackson.databind.ObjectMapper",
        "mainReadFile",
        "23");
  }

  // ---------- Module 4 - Refactored with PortfolioManager ----------
  public static List<AnnualizedReturn> mainCalculateReturnsAfterRefactor(String[] args)
      throws Exception {

    String filename = args[0];
    LocalDate endDate = LocalDate.parse(args[1]);

    List<PortfolioTrade> trades = readTradesFromJson(filename);
    RestTemplate restTemplate = new RestTemplate();
    PortfolioManager portfolioManager = PortfolioManagerFactory.getPortfolioManager(restTemplate);

    return portfolioManager.calculateAnnualizedReturn(trades, endDate);
  }

  // ---------- Main ----------
  public static void main(String[] args) throws Exception {
    Thread.setDefaultUncaughtExceptionHandler(new UncaughtExceptionHandler());
    ThreadContext.put("runId", UUID.randomUUID().toString());

    // Module 1
    List<String> symbols = mainReadFile(args);
    System.out.println(symbols);

    // Module 2
    printJsonObject(mainReadQuotes(args));

    // Module 3
    printJsonObject(mainCalculateSingleReturn(args));

    // Module 4 - Refactor
    printJsonObject(mainCalculateReturnsAfterRefactor(args));
  }
}
