package com.crio.warmup.stock.quotes;

import org.springframework.web.client.RestTemplate;

public enum StockQuoteServiceFactory {
    INSTANCE;
//thingo
    public StockQuotesService getService(String provider, RestTemplate restTemplate) {
        if ("tiingo".equalsIgnoreCase(provider)) {
            return new TiingoService(restTemplate);
        } else {
            // Default provider is now Alphavantage
            return new AlphavantageService(restTemplate);
        }
    }
}
