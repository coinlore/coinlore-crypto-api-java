package com.coinlore.cryptoapi;

import static com.coinlore.cryptoapi.MockServer.error;
import static com.coinlore.cryptoapi.MockServer.json;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CoinloreTest {
    private MockServer server;
    private Coinlore client;

    @BeforeEach
    void start() throws Exception {
        server = new MockServer();
        client = Coinlore.builder().baseUrl(server.url()).retryBackoff(Duration.ofMillis(1)).build();
    }

    @AfterEach
    void stop() {
        server.close();
    }

    private static Map<String, String> map(String... pairs) {
        Map<String, String> map = new TreeMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put(pairs[i], pairs[i + 1]);
        }
        return map;
    }

    // ------------------------------------------------------------------ requests

    @Test
    void tickerUrlAndDecimals() {
        server.reply(json(200, "{\"data\":[{\"id\":\"90\",\"symbol\":\"BTC\",\"rank\":1,\"price_usd\":\"48277.551052632\",\"max_supply\":null,"
            + "\"prices\":{\"EUR\":\"44000.1\"}}],\"meta\":{\"synced_at\":\"2026-12-08T10:00:00Z\"}}"));
        ApiResponse response = client.ticker(List.of("90", "80"), new TickersOptions().currencies("EUR", "GBP"));

        assertEquals("id=90,80&currencies=EUR,GBP", server.requests().get(0).uri.getRawQuery());
        Json quote = response.data().get(0);
        assertEquals("BTC", quote.getString("symbol"));
        assertEquals(1, quote.getInt("rank"));
        assertEquals(new BigDecimal("48277.551052632"), quote.getDecimal("price_usd"));
        assertNull(quote.getDecimal("max_supply"));
        assertEquals(new BigDecimal("44000.1"), quote.get("prices").getDecimal("EUR"));
        assertEquals("2026-12-08T10:00:00Z", response.meta().getString("synced_at"));
    }

    @Test
    void routesAndParameters() {
        List<Object[]> cases = new ArrayList<>();
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.price(List.of("btc", "eth"), new PriceOptions().vs("usd", "eur").include("market_cap")),
            "price", map("ids", "btc,eth", "vs", "usd,eur", "include", "market_cap")});
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.search("bitcoin", true), "search", map("q", "bitcoin", "include", "market")});
        cases.add(new Object[] {(Consumer<Coinlore>) Coinlore::assets, "assets", map()});
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.tickers(new TickersOptions().start(100).limit(50).currency("EUR")),
            "tickers", map("start", "100", "limit", "50", "currency", "EUR")});
        cases.add(new Object[] {(Consumer<Coinlore>) Coinlore::tickers, "tickers", map("start", "0", "limit", "100")});
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.coinInfo("90"), "coin/info", map("id", "90")});
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.ohlcv("90", 30), "coin/ohlcv", map("coin", "90", "limit", "30")});
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.ohlcv("90"), "coin/ohlcv", map("coin", "90")});
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.history("90", "30m", 10), "coin/history", map("id", "90", "interval", "30m", "limit", "10")});
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.sparklines(List.of("bitcoin", "80"), "30d"), "sparklines", map("ids", "bitcoin,80", "period", "30d")});
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.markets("90"), "coin/markets", map("id", "90")});
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.forecast("90"), "coin/forecast", map("id", "90")});
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.liquidity("90"), "coin/liquidity", map("id", "90")});
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.socialStats("90"), "coin/social_stats", map("id", "90")});
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.compare(List.of("90", "ethereum"), 30), "compare", map("ids", "90,ethereum", "days", "30")});
        cases.add(new Object[] {(Consumer<Coinlore>) Coinlore::currencies, "currencies", map()});
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.convert("bitcoin", "EUR", new BigDecimal("0.50")), "convert", map("from", "bitcoin", "to", "EUR", "amount", "0.5")});
        cases.add(new Object[] {(Consumer<Coinlore>) Coinlore::sectors, "sectors", map()});
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.sector("defi", 100, 50), "sector", map("id", "defi", "start", "100", "limit", "50")});
        cases.add(new Object[] {(Consumer<Coinlore>) Coinlore::exchanges, "exchanges", map()});
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.exchange("5"), "exchange", map("id", "5")});
        cases.add(new Object[] {(Consumer<Coinlore>) Coinlore::globalMarket, "global", map()});
        cases.add(new Object[] {(Consumer<Coinlore>) Coinlore::fearAndGreed, "fear-and-greed", map()});
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.movers("7d"), "movers", map("sort", "7d")});
        cases.add(new Object[] {(Consumer<Coinlore>) c -> c.screener(new ScreenerOptions().maxRsi(30).rating("bullish")),
            "screener", map("max_rsi", "30", "rating", "bullish", "start", "0", "limit", "20")});

        server.always(json(200, "{\"data\":{}}"));
        for (int i = 0; i < cases.size(); i++) {
            @SuppressWarnings("unchecked")
            Consumer<Coinlore> call = (Consumer<Coinlore>) cases.get(i)[0];
            call.accept(client);
            MockServer.Request request = server.requests().get(i);
            assertEquals("/api/v2/" + cases.get(i)[1] + "/", request.uri.getPath());
            assertEquals(cases.get(i)[2], request.query(), (String) cases.get(i)[1]);
        }
    }

    @Test
    void wrapsTheTwoUnwrappedRoutes() {
        server.reply(json(200, "{\"id\":\"90\",\"rating\":\"sell\",\"indicators\":{\"rsi_14\":41.5,\"macd\":null}}"));
        server.reply(json(200, "{\"data\":{\"id\":\"90\",\"returns\":{\"7d\":1.25}}}"));
        Json technicals = client.technicals("90").data();
        assertEquals("sell", technicals.getString("rating"));
        assertEquals(41.5, technicals.get("indicators").getDouble("rsi_14"));
        assertNull(technicals.get("indicators").getDouble("macd"));
        assertEquals(1.25, client.performance("90").data().get("returns").getDouble("7d"));
    }

    @Test
    void sendsNumbersWithoutExponents() {
        server.always(json(200, "{\"data\":[]}"));
        client.screener(new ScreenerOptions().minVolume(1e21).minRsi(0.0000001));
        Map<String, String> query = server.requests().get(0).query();
        assertEquals("1000000000000000000000", query.get("min_volume"));
        assertEquals("0.0000001", query.get("min_rsi"));
        assertNull(Coinlore.plain(Double.NaN));
    }

    @Test
    void sendsHeaders() {
        server.reply(json(200, "{\"data\":{}}"));
        Coinlore custom = Coinlore.builder().baseUrl(server.url()).userAgent("my-bot/2").apiKey("secret").build();
        custom.globalMarket();
        MockServer.Request request = server.requests().get(0);
        assertEquals("coinlore-crypto-api-java/" + Coinlore.VERSION + " my-bot/2", request.header("User-Agent"));
        assertEquals("secret", request.header("X-API-Key"));
    }

    @Test
    void defaultsAndEncoding() {
        Coinlore defaults = new Coinlore();
        assertEquals("https://api.coinlore.net/api/v2/coin/info/?id=90", defaults.url("coin/info", map("id", "90")));
        assertEquals("https://api.coinlore.net/api/v2/search/?q=a%20b%26c", defaults.url("/search/", map("q", "a b&c")));
    }

    @Test
    void csvAndRawGet() {
        server.reply(new MockServer.Reply(200, "time,open\r\n", Map.of(), 0));
        server.reply(json(200, "{\"data\":{\"id\":\"90\",\"big\":123456789012345678901234567890.5}}"));
        assertEquals("time,open\r\n", client.getCsv("coin/ohlcv", map("coin", "90", "limit", "2")));
        assertEquals(map("coin", "90", "limit", "2", "format", "csv"), server.requests().get(0).query());
        Json data = client.get("coin/info", map("id", "90")).data();
        assertEquals(new BigDecimal("123456789012345678901234567890.5"), data.getDecimal("big"));
    }

    // ------------------------------------------------------------------ JSON

    @Test
    void jsonParsing() {
        Json json = Json.parse(" {\"a\":[1,-2.5e3,true,false,null],\"s\":\"\\u00e9\\n\\\"x\\\"\",\"o\":{}} ");
        assertEquals(5, json.get("a").size());
        assertEquals(-2500.0, json.get("a").get(1).asDouble());
        assertTrue(json.get("a").get(2).asBoolean());
        assertTrue(json.get("a").get(4).isNull());
        assertEquals("é\n\"x\"", json.getString("s"));
        assertTrue(json.get("missing").get(3).get("deeper").isMissing());
        assertNull(json.get("missing").asString());
        assertEquals("{\"a\":[1,-2.5e3,true,false,null],\"s\":\"é\\n\\\"x\\\"\",\"o\":{}}", json.toString());
        for (String bad : new String[] {"", "{", "[1,]", "{\"a\" 1}", "01x", "\"unterminated", "nul", "[1] 2"}) {
            assertThrows(IllegalArgumentException.class, () -> Json.parse(bad), bad);
        }
    }

    // ------------------------------------------------------------------ errors

    @Test
    void errorClasses() {
        Object[][] cases = {
            {400, "invalid_parameter", InvalidParameterException.class},
            {404, "coin_not_found", NotFoundException.class},
            {404, "forecast_not_available", NotFoundException.class},
            {405, "method_not_allowed", ApiException.class},
            {500, "internal_error", ServerException.class},
        };
        for (Object[] c : cases) {
            int status = (Integer) c[0];
            server.reply(error(status, (String) c[1]));
            ApiException e = assertThrows(ApiException.class, () -> client.coinInfo("1"));
            assertEquals(c[2], e.getClass());
            assertEquals(status, e.status());
            assertEquals(c[1], e.errorCode());
            assertEquals(status + " " + c[1] + ": Nope.", e.getMessage());
        }
    }

    @Test
    void nonJsonErrorBody() {
        server.always(new MockServer.Reply(502, "<html>Bad Gateway</html>", Map.of(), 0));
        ServerException e = assertThrows(ServerException.class, client::globalMarket);
        assertNull(e.errorCode());
        assertEquals("502: HTTP 502", e.getMessage());
    }

    @Test
    void invalidJsonOnSuccess() {
        server.reply(json(200, "not json"));
        CoinloreException e = assertThrows(CoinloreException.class, client::globalMarket);
        assertTrue(e.getMessage().contains("invalid JSON for global"));
    }

    // ------------------------------------------------------------------ retries

    @Test
    void retriesThenSucceeds() {
        server.reply(error(503, "data_unavailable")).reply(new MockServer.Reply(502, "", Map.of(), 0)).reply(json(200, "{\"data\":{\"coins_count\":5}}"));
        assertEquals(5, client.globalMarket().data().getInt("coins_count"));
        assertEquals(3, server.requests().size());
    }

    @Test
    void givesUpAfterMaxRetries() {
        server.always(error(503, "data_unavailable"));
        DataUnavailableException e = assertThrows(DataUnavailableException.class, client::globalMarket);
        assertInstanceOf(ServerException.class, e);
        assertEquals(3, server.requests().size());
    }

    @Test
    void followsRetryAfter() {
        server.reply(new MockServer.Reply(429, "{}", Map.of("Retry-After", "0"), 0)).reply(json(200, "{\"data\":{}}"));
        client.globalMarket();
        assertEquals(2, server.requests().size());
        Duration backoff = Duration.ofMillis(500);
        assertEquals(Duration.ofSeconds(3), Coinlore.retryDelay(0, "3", backoff));
        assertEquals(Duration.ofSeconds(30), Coinlore.retryDelay(0, "120", backoff));
        for (int attempt = 0; attempt < 8; attempt++) {
            long base = Math.min(8000, 500L << attempt);
            long delay = Coinlore.retryDelay(attempt, "Wed, 21 Oct 2026 07:28:00 GMT", backoff).toMillis();
            assertTrue(delay >= base / 2 && delay <= base, attempt + ": " + delay);
        }
    }

    @Test
    void rateLimitWithoutRetries() {
        server.always(error(429, "rate_limited"));
        Coinlore noRetries = Coinlore.builder().baseUrl(server.url()).maxRetries(0).build();
        assertThrows(RateLimitException.class, noRetries::globalMarket);
        assertEquals(1, server.requests().size());
    }

    @Test
    void doesNotRetryClientErrors() {
        server.always(error(404, "coin_not_found"));
        assertThrows(NotFoundException.class, () -> client.ticker(List.of("999999")));
        assertEquals(1, server.requests().size());
    }

    @Test
    void retriesNetworkErrors() throws Exception {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        } // nothing listens there now
        Coinlore unreachable = Coinlore.builder().baseUrl("http://127.0.0.1:" + port).retryBackoff(Duration.ofMillis(1)).build();
        ConnectionException e = assertThrows(ConnectionException.class, unreachable::globalMarket);
        assertFalse(e.isTimeout());
    }

    @Test
    void timesOut() {
        server.reply(new MockServer.Reply(200, "{\"data\":{}}", Map.of(), 2000));
        Coinlore impatient = Coinlore.builder().baseUrl(server.url()).timeout(Duration.ofMillis(100)).maxRetries(0).build();
        ConnectionException e = assertThrows(ConnectionException.class, impatient::globalMarket);
        assertTrue(e.isTimeout());
        assertTrue(e.getMessage().contains("no response within 100 ms"), e.getMessage());
    }

    // ------------------------------------------------------------------ pagination

    @Test
    void iterTickersFollowsNextStart() {
        server.reply(json(200, "{\"data\":[{\"id\":\"1\"},{\"id\":\"2\"}],\"meta\":{\"next_start\":2}}"));
        server.reply(json(200, "{\"data\":[{\"id\":\"3\"}],\"meta\":{\"next_start\":null}}"));
        List<String> ids = new ArrayList<>();
        for (Json quote : client.iterTickers(new TickersOptions().limit(2))) {
            ids.add(quote.getString("id"));
        }
        assertEquals(List.of("1", "2", "3"), ids);
        assertEquals(map("start", "2", "limit", "2"), server.requests().get(1).query());
    }

    @Test
    void iterationStopsOnErrors() {
        server.reply(json(200, "{\"data\":[{\"id\":\"1\"}],\"meta\":{\"next_start\":1}}")).reply(error(404, "sector_not_found"));
        java.util.Iterator<Json> pages = client.iterSector("defi").iterator();
        assertEquals("1", pages.next().getString("id"));
        assertThrows(NotFoundException.class, pages::hasNext);
        assertFalse(pages.hasNext());
    }

    @Test
    void iterScreenerStopsWhenNextStartDoesNotAdvance() {
        server.reply(json(200, "{\"data\":[{\"id\":\"1\",\"rsi_14\":25.5}],\"meta\":{\"next_start\":0}}"));
        List<Json> rows = new ArrayList<>();
        client.iterScreener(new ScreenerOptions().maxRsi(30)).forEach(rows::add);
        assertEquals(1, rows.size());
        assertEquals(25.5, rows.get(0).getDouble("rsi_14"));
        assertEquals(1, server.requests().size());
        assertEquals("100", server.requests().get(0).query().get("limit"));
    }

    // ------------------------------------------------------------------ release

    @Test
    void versionMatchesThePomAndChangelog() throws Exception {
        String pom = Files.readString(Path.of("pom.xml"));
        Matcher version = Pattern.compile("<artifactId>coinlore-crypto-api</artifactId>\\s*<version>([^<]+)</version>").matcher(pom);
        assertTrue(version.find());
        assertEquals(version.group(1), Coinlore.VERSION);
        Matcher changelog = Pattern.compile("(?m)^## (\\S+)").matcher(Files.readString(Path.of("CHANGELOG.md")));
        assertTrue(changelog.find());
        assertEquals(Coinlore.VERSION, changelog.group(1));
    }
}
