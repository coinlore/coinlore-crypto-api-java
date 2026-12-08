package com.coinlore.cryptoapi;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntFunction;
import javax.net.ssl.SSLHandshakeException;

/**
 * Client for the CoinLore cryptocurrency API v2. It is thread-safe: create one and share it.
 *
 * <pre>{@code
 * Coinlore client = new Coinlore();
 * ApiResponse prices = client.price(List.of("bitcoin", "ethereum"));
 * BigDecimal usd = prices.data().get("bitcoin").get("prices").getDecimal("USD");
 * }</pre>
 *
 * <p>Every method returns the API's JSON as an {@link ApiResponse}. Prices, volumes,
 * supplies and percentage changes are decimal strings, read exactly with
 * {@link Json#asDecimal()}. Errors are unchecked {@link CoinloreException}s.
 */
public final class Coinlore {
    /** This library's version, sent in the User-Agent header. */
    public static final String VERSION = "1.0.0";

    /** The official API host. */
    public static final String DEFAULT_BASE_URL = "https://api.coinlore.net";

    private final String baseUrl;
    private final Duration timeout;
    private final int maxRetries;
    private final Duration retryBackoff;
    private final String apiKey;
    private final String userAgent;
    private final HttpClient http;

    /** A client with the default settings. */
    public Coinlore() {
        this(builder());
    }

    private Coinlore(Builder builder) {
        this.baseUrl = builder.baseUrl;
        this.timeout = builder.timeout;
        this.maxRetries = builder.maxRetries;
        this.retryBackoff = builder.retryBackoff;
        this.apiKey = builder.apiKey;
        String agent = "coinlore-crypto-api-java/" + VERSION;
        this.userAgent = builder.userAgent == null ? agent : agent + " " + builder.userAgent;
        this.http = builder.http != null
            ? builder.http
            : HttpClient.newBuilder()
                .connectTimeout(builder.timeout)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /** A builder for custom settings. */
    public static Builder builder() {
        return new Builder();
    }

    /** Builds a {@link Coinlore} client. */
    public static final class Builder {
        private String baseUrl = DEFAULT_BASE_URL;
        private Duration timeout = Duration.ofSeconds(10);
        private int maxRetries = 2;
        private Duration retryBackoff = Duration.ofMillis(500);
        private String apiKey;
        private String userAgent;
        private HttpClient http;

        private Builder() {
        }

        /**
         * The API host, without {@code /api/v2}. Default {@link #DEFAULT_BASE_URL}. Change it
         * only to route requests through your own proxy or mirror.
         */
        public Builder baseUrl(String baseUrl) {
            this.baseUrl = Objects.requireNonNull(baseUrl).replaceAll("/+$", "");
            return this;
        }

        /** How long each attempt may take. Default 10 seconds. */
        public Builder timeout(Duration timeout) {
            this.timeout = Objects.requireNonNull(timeout);
            return this;
        }

        /**
         * Extra attempts after a network error or an HTTP 429, 502, 503 or 504 response.
         * Default 2; 0 disables retries.
         */
        public Builder maxRetries(int maxRetries) {
            this.maxRetries = Math.max(0, maxRetries);
            return this;
        }

        /**
         * The first retry wait, doubled for each later attempt up to 8 seconds, with jitter.
         * Default 500 ms. A Retry-After header takes precedence, up to 30 seconds.
         */
        public Builder retryBackoff(Duration retryBackoff) {
            this.retryBackoff = Objects.requireNonNull(retryBackoff);
            return this;
        }

        /** An optional key, sent as X-API-Key. The public API needs none. */
        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey == null || apiKey.isEmpty() ? null : apiKey;
            return this;
        }

        /** Text added to the User-Agent header, such as your app's name. */
        public Builder userAgent(String userAgent) {
            this.userAgent = userAgent == null || userAgent.isEmpty() ? null : userAgent;
            return this;
        }

        /** The HTTP client, such as one with a proxy. */
        public Builder httpClient(HttpClient http) {
            this.http = http;
            return this;
        }

        /** Builds the client. */
        public Coinlore build() {
            return new Coinlore(this);
        }
    }

    // ------------------------------------------------------------------ coins and quotes

    /**
     * Prices for up to 100 coins by ID, slug or symbol. {@code data} is keyed by each
     * identifier as given. Unknown identifiers are listed in {@code meta.not_found}.
     */
    public ApiResponse price(List<String> ids) {
        return price(ids, new PriceOptions());
    }

    /** Prices for up to 100 coins, in several currencies and with extra fields. */
    public ApiResponse price(List<String> ids, PriceOptions options) {
        return get("price", params("ids", join(ids), "vs", join(options.vs), "include", join(options.include)));
    }

    /** Coins matching a name, symbol, slug or token contract address, best match first (up to 20). */
    public ApiResponse search(String query) {
        return search(query, false);
    }

    /** Like {@link #search(String)}; {@code includeMarket} adds price_usd and percent_change_24h. */
    public ApiResponse search(String query, boolean includeMarket) {
        return get("search", params("q", query, "include", includeMarket ? "market" : null));
    }

    /** The asset directory. */
    public ApiResponse assets() {
        return get("assets", params());
    }

    /** Quotes for up to 100 coin IDs, in request order. */
    public ApiResponse ticker(List<String> ids) {
        return ticker(ids, new TickersOptions());
    }

    /** Quotes for up to 100 coin IDs, with {@code currency} or {@code currencies} from the options. */
    public ApiResponse ticker(List<String> ids, TickersOptions options) {
        return get("ticker", params("id", join(ids), "currency", options.currency, "currencies", join(options.currencies)));
    }

    /** The first page of quotes for all coins, by rank. */
    public ApiResponse tickers() {
        return tickers(new TickersOptions());
    }

    /**
     * One page of quotes for all coins, by rank. {@code meta.next_start} is the next page's
     * start, or null at the end.
     */
    public ApiResponse tickers(TickersOptions options) {
        return get("tickers", params(
            "start", String.valueOf(options.start),
            "limit", String.valueOf(options.limit),
            "currency", options.currency,
            "currencies", join(options.currencies)));
    }

    /** Every coin's quote, fetching pages as needed. */
    public Iterable<Json> iterTickers() {
        return iterTickers(new TickersOptions());
    }

    /**
     * Every coin's quote, fetching pages of {@code options.limit} (default 100) as needed.
     *
     * <pre>{@code
     * for (Json quote : client.iterTickers()) {
     *     System.out.println(quote.getString("symbol") + " " + quote.getDecimal("price_usd"));
     * }
     * }</pre>
     */
    public Iterable<Json> iterTickers(TickersOptions options) {
        TickersOptions base = options.copy();
        return () -> new Pages(start -> tickers(base.copy().start(start)));
    }

    /** Coin details, links, supply, price milestones, sectors and contracts. */
    public ApiResponse coinInfo(String coinId) {
        return get("coin/info", params("id", coinId));
    }

    /** Daily USD candles, newest first: the last 365. */
    public ApiResponse ohlcv(String coinId) {
        return get("coin/ohlcv", params("coin", coinId));
    }

    /** Daily USD candles, newest first. {@code limit} is 1-365. */
    public ApiResponse ohlcv(String coinId, int limit) {
        return get("coin/ohlcv", params("coin", coinId, "limit", String.valueOf(limit)));
    }

    /** USD prices over the last 24 hours, oldest first, hourly. */
    public ApiResponse history(String coinId) {
        return history(coinId, null, null);
    }

    /**
     * USD prices over the last 24 hours, oldest first. {@code interval} is {@code 1h}
     * (default, up to 24 points) or {@code 30m} (up to 48); either argument may be null.
     */
    public ApiResponse history(String coinId, String interval, Integer limit) {
        return get("coin/history", params("id", coinId, "interval", interval, "limit", limit == null ? null : limit.toString()));
    }

    /** Chart-ready USD price series for up to 20 coins over 7 days. */
    public ApiResponse sparklines(List<String> ids) {
        return sparklines(ids, null);
    }

    /**
     * Chart-ready USD price series for up to 20 coins. {@code period} is {@code 24h},
     * {@code 7d} (default), {@code 30d}, {@code 90d} or {@code 1y}. Unlike other routes,
     * the response also has period, interval_seconds, start_at and currency at the top level.
     */
    public ApiResponse sparklines(List<String> ids, String period) {
        return get("sparklines", params("ids", join(ids), "period", period));
    }

    /** Up to 50 markets for a coin, highest USD volume first. */
    public ApiResponse markets(String coinId) {
        return get("coin/markets", params("id", coinId));
    }

    /**
     * The daily technical rating, signal counts and indicators. Throws
     * {@link NotFoundException} with code {@code technicals_not_available} when the coin
     * has no current data.
     */
    public ApiResponse technicals(String coinId) {
        return getWrapped("coin/technicals", params("id", coinId));
    }

    /**
     * Model price projections: tomorrow, 7 days and coming years. They are model output, not
     * guaranteed prices. Throws {@link NotFoundException} with code
     * {@code forecast_not_available} when the coin has none.
     */
    public ApiResponse forecast(String coinId) {
        return get("coin/forecast", params("id", coinId));
    }

    /** Liquidity rating, active exchange and pair counts, and data quality. */
    public ApiResponse liquidity(String coinId) {
        return get("coin/liquidity", params("id", coinId));
    }

    /** 7d, 30d, 90d, 1y and YTD returns, ATH drawdown and 30-day volatility. */
    public ApiResponse performance(String coinId) {
        return getWrapped("performance", params("id", coinId));
    }

    /** Reddit and Twitter statistics. */
    public ApiResponse socialStats(String coinId) {
        return get("coin/social_stats", params("id", coinId));
    }

    /** Compare 2 to 5 coins over 90 days. */
    public ApiResponse compare(List<String> ids) {
        return get("compare", params("ids", join(ids)));
    }

    /**
     * Compare 2 to 5 coins: returns, volatility, drawdown, correlation and a normalized
     * chart. {@code days} is 7-365.
     */
    public ApiResponse compare(List<String> ids, int days) {
        return get("compare", params("ids", join(ids), "days", String.valueOf(days)));
    }

    // ------------------------------------------------------------------ currencies

    /** Supported currency codes and their rates per USD. */
    public ApiResponse currencies() {
        return get("currencies", params());
    }

    /** Converts 1 unit of a coin to another coin or a fiat currency. */
    public ApiResponse convert(String from, String to) {
        return get("convert", params("from", from, "to", to));
    }

    /**
     * Converts an amount of a coin to another coin or a fiat currency. {@code from} is a coin
     * ID or slug; {@code to} is a coin ID, slug or currency code.
     */
    public ApiResponse convert(String from, String to, BigDecimal amount) {
        return get("convert", params("from", from, "to", to, "amount", amount.stripTrailingZeros().toPlainString()));
    }

    // ------------------------------------------------------------------ sectors

    /** Every sector with its member count, market cap, volume and change. */
    public ApiResponse sectors() {
        return get("sectors", params());
    }

    /** The first 100 member quotes of a sector, by market cap. */
    public ApiResponse sector(String sectorId) {
        return sector(sectorId, 0, 100);
    }

    /** One page of a sector's member quotes, by market cap. {@code limit} is 1-100. */
    public ApiResponse sector(String sectorId, int start, int limit) {
        return get("sector", params("id", sectorId, "start", String.valueOf(start), "limit", String.valueOf(limit)));
    }

    /** Every member quote of a sector, fetching pages as needed. */
    public Iterable<Json> iterSector(String sectorId) {
        return () -> new Pages(start -> sector(sectorId, start, 100));
    }

    // ------------------------------------------------------------------ exchanges

    /** The exchange directory. */
    public ApiResponse exchanges() {
        return get("exchanges", params());
    }

    /** Exchange details and up to 100 trading pairs. */
    public ApiResponse exchange(String exchangeId) {
        return get("exchange", params("id", exchangeId));
    }

    // ------------------------------------------------------------------ market overview

    /** Total market cap and volume, dominance and 24-hour changes. */
    public ApiResponse globalMarket() {
        return get("global", params());
    }

    /** The Crypto Fear &amp; Greed Index (0-100) from alternative.me. */
    public ApiResponse fearAndGreed() {
        return get("fear-and-greed", params());
    }

    /** Up to 20 biggest winners and losers over 24 hours. */
    public ApiResponse movers() {
        return movers(null);
    }

    /** Up to 20 biggest winners and losers. {@code sort} is {@code 1h}, {@code 24h} or {@code 7d}. */
    public ApiResponse movers(String sort) {
        return get("movers", params("sort", sort));
    }

    /** Coins matching every given filter. */
    public ApiResponse screener(ScreenerOptions options) {
        return get("screener", params(
            "min_rsi", plain(options.minRsi),
            "max_rsi", plain(options.maxRsi),
            "min_volume", plain(options.minVolume),
            "min_market_cap", plain(options.minMarketCap),
            "category", options.category,
            "rating", options.rating,
            "sort", options.sort,
            "order", options.order,
            "start", String.valueOf(options.start),
            "limit", String.valueOf(options.limit == null ? 20 : options.limit)));
    }

    /** Every coin matching the filters, fetching pages of {@code options.limit} (default 100). */
    public Iterable<Json> iterScreener(ScreenerOptions options) {
        ScreenerOptions base = options.copy();
        if (base.limit == null) {
            base.limit = 100;
        }
        return () -> new Pages(start -> screener(base.copy().start(start)));
    }

    // ------------------------------------------------------------------ raw access

    /**
     * Calls any v2 route and returns its JSON. {@code path} is relative to {@code /api/v2/},
     * such as {@code coin/info}. Null values are left out. Use it for routes added after
     * this release.
     */
    public ApiResponse get(String path, Map<String, String> params) {
        String body = request(path, params);
        try {
            return new ApiResponse(Json.parse(body));
        } catch (IllegalArgumentException e) {
            throw new CoinloreException("The API returned invalid JSON for " + path, e);
        }
    }

    /** Calls a route as CSV. Supported by price, tickers, coin/ohlcv and coin/history. */
    public String getCsv(String path, Map<String, String> params) {
        Map<String, String> query = new LinkedHashMap<>(params);
        query.remove("format");
        query.put("format", "csv");
        return request(path, query);
    }

    /** The full URL for a route and parameters. Null values are left out. */
    public String url(String path, Map<String, String> params) {
        StringBuilder url = new StringBuilder(baseUrl).append("/api/v2/").append(path.replaceAll("^/+|/+$", "")).append('/');
        char separator = '?';
        for (Map.Entry<String, String> param : params.entrySet()) {
            if (param.getValue() == null || param.getValue().isEmpty()) {
                continue;
            }
            url.append(separator).append(encode(param.getKey())).append('=').append(encode(param.getValue()));
            separator = '&';
        }
        return url.toString();
    }

    // ------------------------------------------------------------------ internals

    // /coin/technicals/ and /performance/ return their fields at the top level, unlike every
    // other v2 route. Wrap them in the same shape, and keep working if the API starts
    // wrapping them itself.
    private ApiResponse getWrapped(String path, Map<String, String> params) {
        ApiResponse response = get(path, params);
        Json json = response.json();
        if (json.has("data")) {
            return response;
        }
        Map<String, Json> wrapped = new LinkedHashMap<>();
        wrapped.put("data", json);
        return new ApiResponse(Json.object(wrapped));
    }

    private String request(String path, Map<String, String> params) {
        URI uri = URI.create(url(path, params));
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
            .GET()
            .timeout(timeout)
            .header("Accept", "application/json, text/csv")
            .header("User-Agent", userAgent);
        if (apiKey != null) {
            builder.header("X-API-Key", apiKey);
        }
        HttpRequest request = builder.build();

        for (int attempt = 0; ; attempt++) {
            HttpResponse<String> response;
            try {
                response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ConnectionException("Interrupted while calling " + uri, e, false);
            } catch (IOException e) {
                boolean timedOut = e instanceof HttpTimeoutException;
                if (attempt < maxRetries && !isCertificateError(e)) {
                    pause(retryDelay(attempt, null, retryBackoff), uri);
                    continue;
                }
                String reason = timedOut ? "no response within " + timeout.toMillis() + " ms" : String.valueOf(e.getMessage());
                throw new ConnectionException("Could not reach " + uri + ": " + reason, e, timedOut);
            }

            int status = response.statusCode();
            if (status >= 200 && status < 300) {
                return response.body();
            }
            if (isRetryable(status) && attempt < maxRetries) {
                pause(retryDelay(attempt, retryAfter(response.headers()), retryBackoff), uri);
                continue;
            }
            throw apiError(status, response.body());
        }
    }

    private static void pause(Duration delay, URI uri) {
        try {
            Thread.sleep(delay.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ConnectionException("Interrupted while retrying " + uri, e, false);
        }
    }

    private static boolean isRetryable(int status) {
        return status == 429 || status == 502 || status == 503 || status == 504;
    }

    private static String retryAfter(HttpHeaders headers) {
        return headers.firstValue("Retry-After").orElse(null);
    }

    static Duration retryDelay(int attempt, String retryAfter, Duration backoff) {
        if (retryAfter != null) {
            try {
                double seconds = Double.parseDouble(retryAfter.trim());
                if (Double.isFinite(seconds)) {
                    return Duration.ofMillis(Math.round(Math.min(30, Math.max(0, seconds)) * 1000));
                }
            } catch (NumberFormatException e) {
                // An HTTP date or junk: fall back to backoff.
            }
        }
        long base = Math.min(8000, backoff.toMillis() << Math.min(attempt, 16));
        return Duration.ofMillis(Math.round(base * (0.5 + ThreadLocalRandom.current().nextDouble() / 2)));
    }

    private static boolean isCertificateError(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof SSLHandshakeException
                || cause instanceof java.security.cert.CertificateException
                || cause instanceof java.security.cert.CertPathValidatorException) {
                return true;
            }
        }
        return false;
    }

    private static ApiException apiError(int status, String body) {
        String code = null;
        String message = "HTTP " + status;
        try {
            Json error = Json.parse(body).get("error");
            if (error.getString("code") != null && error.get("code").type() == Json.Type.STRING) {
                code = error.getString("code");
            }
            if (error.get("message").type() == Json.Type.STRING) {
                message = error.getString("message");
            }
        } catch (IllegalArgumentException e) {
            // Not JSON, such as a proxy's error page: the status alone is enough.
        }
        return ApiException.of(status, code, message, body);
    }

    private static Map<String, String> params(String... pairs) {
        Map<String, String> params = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            params.put(pairs[i], pairs[i + 1]);
        }
        return params;
    }

    private static String join(List<String> values) {
        return values == null || values.isEmpty() ? null : String.join(",", values);
    }

    // A plain decimal: the API does not accept exponents such as 1.0E-7.
    static String plain(Double value) {
        if (value == null || !Double.isFinite(value)) {
            return null;
        }
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    // Percent-encodes a query component, keeping commas readable as list separators.
    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8).replace("+", "%20").replace("%2C", ",");
    }

    /** Lazily fetched pages, following meta.next_start. */
    private static final class Pages implements Iterator<Json> {
        private final IntFunction<ApiResponse> fetch;
        private final Deque<Json> buffer = new ArrayDeque<>();
        private Integer nextStart = 0;

        Pages(IntFunction<ApiResponse> fetch) {
            this.fetch = fetch;
        }

        @Override
        public boolean hasNext() {
            while (buffer.isEmpty() && nextStart != null) {
                int start = nextStart;
                nextStart = null; // stop after an exception
                ApiResponse page = fetch.apply(start);
                List<Json> rows = new ArrayList<>(page.data().items());
                buffer.addAll(rows);
                Integer next = page.meta().getInt("next_start");
                // Stop at the end, and guard against a page that would not move forward.
                nextStart = next != null && next > start ? next : null;
            }
            return !buffer.isEmpty();
        }

        @Override
        public Json next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }
            return buffer.removeFirst();
        }
    }
}
