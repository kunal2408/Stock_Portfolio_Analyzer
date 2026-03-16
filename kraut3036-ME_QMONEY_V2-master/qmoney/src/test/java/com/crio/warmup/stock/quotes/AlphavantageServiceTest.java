package com.crio.warmup.stock.quotes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.crio.warmup.stock.dto.Candle;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.springframework.web.client.RestTemplate;

class AlphavantageServiceTest {

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private AlphavantageService alphavantageService;

    private String mockJson;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        // Mocked JSON response for AAPL
        mockJson = "{\n" +
                "  \"Time Series (Daily)\": {\n" +
                "    \"2019-01-04\": {\"1. open\": \"144.53\", \"2. high\": \"148.55\", \"3. low\": \"143.80\", \"4. close\": \"148.26\", \"5. adjusted close\": \"146.05\", \"6. volume\": \"58607070\"},\n" +
                "    \"2019-01-03\": {\"1. open\": \"143.98\", \"2. high\": \"145.72\", \"3. low\": \"142.00\", \"4. close\": \"142.19\", \"5. adjusted close\": \"140.07\", \"6. volume\": \"91312195\"},\n" +
                "    \"2019-01-02\": {\"1. open\": \"154.89\", \"2. high\": \"158.85\", \"3. low\": \"154.23\", \"4. close\": \"157.92\", \"5. adjusted close\": \"155.57\", \"6. volume\": \"37039737\"}\n" +
                "  }\n" +
                "}";
    }

    @Test
    void getStockQuoteSingle() throws Exception {
        // Mock RestTemplate call
        Mockito.when(restTemplate.getForObject(Mockito.anyString(), Mockito.eq(String.class)))
               .thenReturn(mockJson);

        // Call the service
        List<Candle> candles = alphavantageService.getStockQuote(
                "AAPL",
                LocalDate.parse("2019-01-02"),
                LocalDate.parse("2019-01-04")
        );

        // Assertions
        assertEquals(3, candles.size());
        assertEquals(154.89, candles.get(0).getOpen(), 0.01);
        assertEquals(148.26, candles.get(2).getClose(), 0.01);
        assertEquals(LocalDate.parse("2019-01-04"), candles.get(2).getDate());
    }
}
