package com.crio.warmup.stock.portfolio;

import com.crio.warmup.stock.quotes.StockQuotesService;
import com.crio.warmup.stock.quotes.StockQuoteServiceFactory;
import org.springframework.web.client.RestTemplate;

public class PortfolioManagerFactory {

  // Deprecated method: earlier version using only RestTemplate
  @Deprecated
  public static PortfolioManager getPortfolioManager(RestTemplate restTemplate) {
    return new PortfolioManagerImpl(restTemplate);
  }

  // Refactored method: uses StockQuoteServiceFactory
  public static PortfolioManager getPortfolioManager(String provider, RestTemplate restTemplate) {
    StockQuotesService stockQuotesService =
        StockQuoteServiceFactory.INSTANCE.getService(provider, restTemplate);
    return new PortfolioManagerImpl(stockQuotesService);
  }
}
