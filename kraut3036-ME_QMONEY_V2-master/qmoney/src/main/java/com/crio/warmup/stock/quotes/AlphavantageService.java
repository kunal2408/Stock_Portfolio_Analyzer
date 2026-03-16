package com.crio.warmup.stock.quotes;

import com.crio.warmup.stock.dto.AlphavantageCandle;
import com.crio.warmup.stock.dto.AlphavantageDailyResponse;
import com.crio.warmup.stock.dto.Candle;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.web.client.RestTemplate;

public class AlphavantageService implements StockQuotesService {

    private final RestTemplate restTemplate;

    public AlphavantageService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }
// this is overrides
    @Override
    public List<Candle> getStockQuote(String symbol, LocalDate from, LocalDate to)
        throws JsonProcessingException {

        String url = buildUri(symbol);
        String response = restTemplate.getForObject(url, String.class);

        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        // Deserialize JSON into wrapper object
        AlphavantageDailyResponse dailyResponse =
            objectMapper.readValue(response, AlphavantageDailyResponse.class);

        // Convert Map<String, AlphavantageCandle> to List<Candle> and set the date
        return dailyResponse.getDailySeries().entrySet().stream()
            .map(entry -> {
                AlphavantageCandle candle = entry.getValue();
                candle.setDate(LocalDate.parse(entry.getKey()));
                return candle;
            })
            .filter(c -> !c.getDate().isBefore(from) && !c.getDate().isAfter(to))
            .sorted(Comparator.comparing(Candle::getDate))
            .collect(Collectors.toList());
    }

    protected String buildUri(String symbol) {
        String token = System.getenv("ALPHAVANTAGE_API_TOKEN");
        if (token == null || token.isEmpty()) {
            throw new IllegalArgumentException("Environment variable ALPHAVANTAGE_API_TOKEN not set.");
        }

        return String.format(
            "https://www.alphavantage.co/query?function=TIME_SERIES_DAILY_ADJUSTED&symbol=%s&outputsize=full&apikey=%s",
            symbol, token
        );
    }
}
