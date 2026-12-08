# Free Crypto API for Java – CoinLore SDK

[![Maven Central](https://img.shields.io/maven-central/v/com.coinlore/coinlore-crypto-api.svg)](https://central.sonatype.com/artifact/com.coinlore/coinlore-crypto-api)
[![Java 11+](https://img.shields.io/badge/java-11%2B-orange.svg)](https://central.sonatype.com/artifact/com.coinlore/coinlore-crypto-api)
[![Tests](https://github.com/coinlore/coinlore-crypto-api-java/actions/workflows/tests.yml/badge.svg)](https://github.com/coinlore/coinlore-crypto-api-java/actions/workflows/tests.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](https://github.com/coinlore/coinlore-crypto-api-java/blob/main/LICENSE)
[![API v2](https://img.shields.io/badge/API-v2-orange.svg)](https://www.coinlore.com/cryptocurrency-data-api)
[![API key: not required](https://img.shields.io/badge/API%20key-not%20required-brightgreen.svg)](https://www.coinlore.com/cryptocurrency-data-api)

**Free Crypto API for Java. 15,000+ cryptocurrencies. 26 endpoints. No API key or registration required for public API access.**

The official Java SDK for the free [CoinLore Cryptocurrency API](https://www.coinlore.com/cryptocurrency-data-api) (v2). Access live cryptocurrency prices, historical market data, market capitalization, trading volume and advanced crypto analytics for 15,000+ cryptocurrencies, from Java, Kotlin, Scala or any JVM language.

[API documentation](https://www.coinlore.com/cryptocurrency-data-api) · [Javadoc](https://javadoc.io/doc/com.coinlore/coinlore-crypto-api) · [MCP server for AI assistants](https://www.coinlore.com/crypto-mcp-server) · [CoinLore website](https://www.coinlore.com) · [Changelog](https://github.com/coinlore/coinlore-crypto-api-java/blob/main/CHANGELOG.md) · [Report an issue](https://github.com/coinlore/coinlore-crypto-api-java/issues)

## Installation

Maven:

```xml
<dependency>
    <groupId>com.coinlore</groupId>
    <artifactId>coinlore-crypto-api</artifactId>
    <version>1.0.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("com.coinlore:coinlore-crypto-api:1.0.0")
```

Requires Java 11 or later. Tested on Java 11, 17, 21 and 25.

## Quick start

```java
import com.coinlore.cryptoapi.Coinlore;
import com.coinlore.cryptoapi.ApiResponse;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        Coinlore client = new Coinlore();

        // Get Bitcoin and Ethereum prices
        ApiResponse prices = client.price(List.of("bitcoin", "ethereum"));
        System.out.println(prices.data().get("bitcoin").get("prices").getDecimal("USD"));   // 48277.551052632

        // Get historical Bitcoin prices: the last 30 daily candles
        ApiResponse candles = client.ohlcv("90", 30);
        System.out.println(candles.data().get(0).getDecimal("close"));

        // Get technical analysis
        System.out.println(client.technicals("90").data().getString("rating"));
    }
}
```

No API key or configuration required.

Every method returns an `ApiResponse` with `data()` and `meta()`, which holds sync times, pagination and sources. Both are `Json` values: read fields with `get`, `getString`, `getDecimal`, `getInt` and similar. A missing key returns `null` instead of throwing, so lookups can be chained. Coins can be named by slug or symbol in `price`, `search`, `compare` and `convert`. Other methods take CoinLore's coin ID as a string (Bitcoin is `"90"`, Ethereum `"80"`), which `price` and `search` return.

Prices, market caps, volumes, supplies and percentage changes arrive as decimal strings, exactly as the API reports them, and `getDecimal()` returns them as `BigDecimal` with no precision lost. Counts, ranks, scores and analytics such as returns, volatility and indicator values are numbers; numbers also keep their exact text.

## Features

- **Live cryptocurrency prices**: Bitcoin, Ethereum, Solana and thousands of altcoins, in USD, BTC and 10+ fiat currencies.
- **Historical market data**: daily OHLCV candles, price history and sparklines.
- **Technical analysis**: RSI, indicators and daily technical ratings.
- **Price predictions**: short-term and long-term model-based forecasts.
- **Exchange data**: trading pairs, volumes, liquidity ratings and market information.
- **Crypto market analytics**: market dominance, the Fear & Greed Index, sectors, performance comparisons and cryptocurrency screening.
- **Zero runtime dependencies**: built on the JDK's `java.net.http`, with its own small JSON parser. No Jackson or Gson version conflicts.
- **Decimal precision**: prices as `BigDecimal`, exactly as the API sends them.
- **Reliable requests**: automatic retries, typed exceptions and lazy iterables for pagination.
- **Thread-safe**: create one client and share it.

## Endpoint coverage

| Category | Features |
| --- | --- |
| Cryptocurrency prices | Live quotes, market caps, trading volumes, prices in 10+ fiat currencies, conversion |
| Historical data | Daily OHLCV candles, intraday prices for the last 24 hours, sparklines |
| Technical analysis | RSI, MACD, moving averages and daily technical ratings |
| Price predictions | Short-term and long-term forecasts |
| Market analytics | Fear & Greed Index, market dominance, top gainers and losers |
| Research tools | Screener, coin comparisons, performance and volatility |
| Exchange data | Trading pairs, liquidity ratings, exchange information |
| Asset discovery | Search by name, symbol or contract address, sectors, asset directory |

## Use cases

- Cryptocurrency portfolio trackers and dashboards
- Spring Boot and Quarkus services that serve crypto prices
- Trading bots and quantitative research
- Cryptocurrency price alerts and market monitoring
- Android back ends and Kotlin applications
- Discord and Telegram crypto bots
- AI agents and cryptocurrency research applications
- Cryptocurrency screeners and market research tools

## AI assistants (MCP)

Working with an AI assistant or agent instead of code? The free [CoinLore MCP server](https://www.coinlore.com/crypto-mcp-server) connects Claude, Cursor, VS Code and other Model Context Protocol clients to the same market data, with 27 read-only tools and no API key. Add this server URL to your client:

```
https://mcp.coinlore.com/mcp
```

See the [MCP server documentation](https://www.coinlore.com/crypto-mcp-server) for setup in each client.

## Examples

```java
// Prices by slug, symbol or ID, in several currencies
client.price(List.of("bitcoin", "eth", "90"), new PriceOptions().vs("usd", "eur").include("change_24h"));

// Full quotes: price, market cap, volume, supply and 1h/24h/7d changes
client.ticker(List.of("90", "80"));

// Find a coin by name or token contract address
client.search("solana");
client.search("0xdac17f958d2ee523a2206206994597c13d831ec7");

// Every coin's quote, 100 per request
for (Json quote : client.iterTickers()) {
    System.out.println(quote.getInt("rank") + " " + quote.getString("symbol") + " " + quote.getDecimal("price_usd"));
}

// Daily candles, newest first, and the last 24 hours of prices
client.ohlcv("90", 30);
client.history("90", "30m", null);

// Coin details, markets, technicals, forecast and liquidity
client.coinInfo("90");
client.markets("90");
client.technicals("90");   // daily rating: strong_buy ... strong_sell
client.forecast("90");     // model projections, not guaranteed prices
client.liquidity("90");    // rating and data quality

// Compare coins and convert amounts
client.compare(List.of("90", "ethereum"), 90);
client.convert("bitcoin", "EUR", new BigDecimal("0.25"));

// Market overview
client.globalMarket();
client.fearAndGreed();
client.movers("24h");

// Oversold large caps with a bullish rating
for (Json coin : client.iterScreener(new ScreenerOptions().maxRsi(30).minMarketCap(1e9).rating("bullish"))) {
    System.out.println(coin.getString("symbol") + " " + coin.getDouble("rsi_14"));
}
```

## Methods

| Method | Route |
| --- | --- |
| `price(ids)`, `price(ids, PriceOptions)` | `/api/v2/price/` |
| `search(query)`, `search(query, includeMarket)` | `/api/v2/search/` |
| `assets()` | `/api/v2/assets/` |
| `ticker(ids)`, `ticker(ids, TickersOptions)` | `/api/v2/ticker/` |
| `tickers()`, `tickers(TickersOptions)`, `iterTickers(...)` | `/api/v2/tickers/` |
| `coinInfo(coinId)` | `/api/v2/coin/info/` |
| `ohlcv(coinId)`, `ohlcv(coinId, limit)` | `/api/v2/coin/ohlcv/` |
| `history(coinId)`, `history(coinId, interval, limit)` | `/api/v2/coin/history/` |
| `sparklines(ids)`, `sparklines(ids, period)` | `/api/v2/sparklines/` |
| `markets(coinId)` | `/api/v2/coin/markets/` |
| `technicals(coinId)` | `/api/v2/coin/technicals/` |
| `forecast(coinId)` | `/api/v2/coin/forecast/` |
| `liquidity(coinId)` | `/api/v2/coin/liquidity/` |
| `performance(coinId)` | `/api/v2/performance/` |
| `socialStats(coinId)` | `/api/v2/coin/social_stats/` |
| `compare(ids)`, `compare(ids, days)` | `/api/v2/compare/` |
| `currencies()` | `/api/v2/currencies/` |
| `convert(from, to)`, `convert(from, to, amount)` | `/api/v2/convert/` |
| `sectors()` | `/api/v2/sectors/` |
| `sector(sectorId)`, `sector(sectorId, start, limit)`, `iterSector(sectorId)` | `/api/v2/sector/` |
| `exchanges()` | `/api/v2/exchanges/` |
| `exchange(exchangeId)` | `/api/v2/exchange/` |
| `globalMarket()` | `/api/v2/global/` |
| `fearAndGreed()` | `/api/v2/fear-and-greed/` |
| `movers()`, `movers(sort)` | `/api/v2/movers/` |
| `screener(ScreenerOptions)`, `iterScreener(ScreenerOptions)` | `/api/v2/screener/` |

`get(path, params)` calls any v2 route, including ones added after this release. `getCsv(path, params)` returns CSV text from routes that support it (`price`, `tickers`, `coin/ohlcv`, `coin/history`):

```java
client.get("coin/info", Map.of("id", "90"));
String csv = client.getCsv("coin/ohlcv", Map.of("coin", "90", "limit", "365"));
```

## Errors

Every exception is unchecked and extends `CoinloreException`.

```java
try {
    client.forecast("12345");
} catch (NotFoundException e) {
    System.out.println(e.errorCode());   // coin_not_found or forecast_not_available
} catch (CoinloreException e) {
    System.out.println("Request failed: " + e.getMessage());
}
```

| Exception | When |
| --- | --- |
| `InvalidParameterException` | HTTP 400, a missing or invalid parameter |
| `NotFoundException` | HTTP 404: unknown coin, exchange or sector, or no data such as `technicals_not_available` |
| `RateLimitException` | HTTP 429 |
| `DataUnavailableException` | HTTP 503, data temporarily unavailable |
| `ServerException` | Other HTTP 5xx |
| `ApiException` | Base of the above; has `status()`, `errorCode()` and `body()` |
| `ConnectionException` | The API could not be reached or did not answer in time; `isTimeout()` tells which |
| `CoinloreException` | Base of every exception here |

Network errors and HTTP 429, 502, 503 and 504 responses are retried twice with backoff, following `Retry-After` when sent. Other errors are thrown at once.

## Data freshness and fair use

Prices are refreshed every few minutes, not tick by tick, and responses can be cached briefly on the way to you. Quote responses include `meta.synced_at`, the time of the price snapshot they come from. Daily data such as OHLCV candles, technical ratings and forecasts update once a day.

The public API has no monthly request quotas. Fair-use and rate limits may apply: keep to around one request per second, cache results you reuse, and avoid polling the same route more often than the data changes. Requests that hit a rate limit throw `RateLimitException` after the client's automatic retries.

## Options

```java
Coinlore client = Coinlore.builder()
    .baseUrl("https://api.coinlore.net")   // the default
    .timeout(Duration.ofSeconds(10))       // per attempt
    .maxRetries(2)                         // 0 disables retries
    .userAgent("my-app/1.0")
    .build();
```

Requests go to the official API host, `https://api.coinlore.net`. Change `baseUrl` only to route requests through your own proxy or mirror. `httpClient` accepts your own `java.net.http.HttpClient`, such as one with a proxy or executor.

## Development

```bash
mvn verify                                   # unit tests, javadoc and jars
COINLORE_LIVE=1 mvn test -Dtest=LiveTest     # calls the real API
```

## License

MIT
