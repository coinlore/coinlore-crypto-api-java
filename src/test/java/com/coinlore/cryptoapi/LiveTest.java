package com.coinlore.cryptoapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/** Calls every method against the real API. Run with: COINLORE_LIVE=1 mvn test -Dtest=LiveTest */
@EnabledIfEnvironmentVariable(named = "COINLORE_LIVE", matches = "1")
class LiveTest {
    private final Coinlore client = System.getenv("COINLORE_BASE_URL") == null
        ? new Coinlore()
        : Coinlore.builder().baseUrl(System.getenv("COINLORE_BASE_URL")).build();

    @Test
    void quotes() {
        Json quote = client.ticker(List.of("90")).data().get(0);
        assertEquals("BTC", quote.getString("symbol"));
        assertTrue(quote.getDecimal("price_usd").compareTo(BigDecimal.ZERO) > 0);
        ApiResponse page = client.tickers(new TickersOptions().limit(2));
        assertEquals(2, page.data().size());
        assertEquals(2, page.meta().getInt("next_start"));
        Json btc = client.price(List.of("btc"), new PriceOptions().vs("usd", "eur").include("market_cap")).data().get("btc");
        assertNotNull(btc.get("prices").getDecimal("EUR"));
        assertNotNull(btc.get("market_cap").getDecimal("USD"));
    }

    @Test
    void everyRoute() {
        Map<String, Function<Coinlore, ApiResponse>> calls = Map.ofEntries(
            Map.entry("search", c -> c.search("bitcoin", true)),
            Map.entry("assets", Coinlore::assets),
            Map.entry("coinInfo", c -> c.coinInfo("90")),
            Map.entry("ohlcv", c -> c.ohlcv("90", 2)),
            Map.entry("history", c -> c.history("90", null, 2)),
            Map.entry("sparklines", c -> c.sparklines(List.of("bitcoin"), "24h")),
            Map.entry("markets", c -> c.markets("90")),
            Map.entry("technicals", c -> c.technicals("90")),
            Map.entry("forecast", c -> c.forecast("90")),
            Map.entry("liquidity", c -> c.liquidity("90")),
            Map.entry("performance", c -> c.performance("90")),
            Map.entry("socialStats", c -> c.socialStats("90")),
            Map.entry("compare", c -> c.compare(List.of("90", "80"), 30)),
            Map.entry("currencies", Coinlore::currencies),
            Map.entry("convert", c -> c.convert("bitcoin", "EUR", new BigDecimal("0.5"))),
            Map.entry("sectors", Coinlore::sectors),
            Map.entry("exchanges", Coinlore::exchanges),
            Map.entry("global", Coinlore::globalMarket),
            Map.entry("fearAndGreed", Coinlore::fearAndGreed),
            Map.entry("movers", Coinlore::movers),
            Map.entry("screener", c -> c.screener(new ScreenerOptions().minMarketCap(1e9).limit(5))));
        calls.forEach((name, call) -> assertTrue(call.apply(client).json().has("data"), name));
        assertNotNull(client.technicals("90").data().getString("rating"));
        assertNotNull(client.forecast("90").data().get("short_term").getDecimal("tomorrow"));
    }

    @Test
    void sectorAndExchange() {
        String sector = client.sectors().data().get(0).getString("id");
        assertTrue(client.sector(sector, 0, 2).meta().has("sector"));
        String exchange = client.exchanges().data().get(0).getString("id");
        assertTrue(client.exchange(exchange).data().isObject());
    }

    @Test
    void csv() {
        String csv = client.getCsv("coin/ohlcv", Map.of("coin", "90", "limit", "2"));
        assertTrue(csv.startsWith("time,"));
        assertEquals(3, csv.trim().split("\r?\n").length);
    }

    @Test
    void errors() {
        NotFoundException e = assertThrows(NotFoundException.class, () -> client.coinInfo("999999999"));
        assertEquals("coin_not_found", e.errorCode());
        assertThrows(InvalidParameterException.class, () -> client.ticker(List.of("abc")));
    }
}
