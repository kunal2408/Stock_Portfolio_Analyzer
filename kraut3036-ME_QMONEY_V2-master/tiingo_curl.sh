#!/bin/bash

# Replace your token here
API_TOKEN="59c598f252f2d74299032a5d08ab67b2f4f9f36a"

# Fetch GOOGL EOD data
curl -H "Content-Type: application/json" \
     -H "Authorization: Token $API_TOKEN" \
     "https://api.tiingo.com/tiingo/daily/GOOGL/prices?startDate=2025-09-01&endDate=2025-09-05"

# Fetch AAPL EOD data
curl -H "Content-Type: application/json" \
     -H "Authorization: Token $API_TOKEN" \
     "https://api.tiingo.com/tiingo/daily/AAPL/prices?startDate=2025-09-01&endDate=2025-09-05"

# Fetch MSFT EOD data
curl -H "Content-Type: application/json" \
     -H "Authorization: Token $API_TOKEN" \
     "https://api.tiingo.com/tiingo/daily/MSFT/prices?startDate=2025-09-01&endDate=2025-09-05"
