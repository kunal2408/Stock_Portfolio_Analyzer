package com.crio.warmup.stock.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AlphavantageDailyResponse {

    @JsonProperty("Time Series (Daily)")
    private Map<String, AlphavantageCandle> dailySeries;

    public Map<String, AlphavantageCandle> getDailySeries() { return dailySeries; }
    public void setDailySeries(Map<String, AlphavantageCandle> dailySeries) { this.dailySeries = dailySeries; }
}
