package com.crio.warmup.stock.quotes;

import com.crio.warmup.stock.dto.Candle;
import com.crio.warmup.stock.dto.TiingoCandle;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.web.client.RestTemplate;

public class TiingoService implements StockQuotesService {

  private final RestTemplate restTemplate;

  // Constructor injection of RestTemplate
  protected TiingoService(RestTemplate restTemplate) {
    this.restTemplate = restTemplate;
  }

  // -----------------------
  // Main Method
  // -----------------------
  @Override
  public List<Candle> getStockQuote(String symbol, LocalDate from, LocalDate to)
      throws JsonProcessingException {

    String url = buildUri(symbol, from, to);

    String response = restTemplate.getForObject(url, String.class);

    ObjectMapper objectMapper = new ObjectMapper();
    objectMapper.registerModule(new JavaTimeModule());

    TiingoCandle[] candles = objectMapper.readValue(response, TiingoCandle[].class);

    if (candles == null) {
      throw new JsonProcessingException("No data returned from Tiingo API for " + symbol) {};
    }

    return Arrays.stream(candles)
        .sorted(Comparator.comparing(Candle::getDate))
        .collect(Collectors.toList());
  }

  // -----------------------
  // Helper Method to Build URL
  // -----------------------
  protected String buildUri(String symbol, LocalDate from, LocalDate to) {
    String token = System.getenv("TIINGO_API_TOKEN"); // safer than hardcoding
    return String.format(
        "https://api.tiingo.com/tiingo/daily/%s/prices?startDate=%s&endDate=%s&token=%s",
        symbol, from.toString(), to.toString(), token);
  }
}
