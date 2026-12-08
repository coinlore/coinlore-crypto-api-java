# Changelog

## 1.0.0

First release, for the CoinLore API v2. Maven coordinates `com.coinlore:coinlore-crypto-api:1.0.0`.

- `Coinlore` client for every v2 route, including forecasts, liquidity, technicals, screener, compare, sectors and fear and greed.
- No runtime dependencies: uses the JDK's `java.net.http`. Java 11+.
- Exact decimals as `BigDecimal` through the `Json` type, which keeps numbers' text.
- Typed exceptions for API error codes, retries for temporary failures, and lazy `Iterable`s for paginated routes.
