package com.coinlore.cryptoapi;

import java.util.Arrays;
import java.util.List;

/**
 * Options of {@link Coinlore#ticker}, {@link Coinlore#tickers} and
 * {@link Coinlore#iterTickers}. {@code start} and {@code limit} apply to pages only.
 */
public final class TickersOptions {
    int start;
    int limit = 100;
    String currency;
    List<String> currencies = List.of();

    /** Offset of the first coin, by rank. Default 0. */
    public TickersOptions start(int start) {
        this.start = start;
        return this;
    }

    /** Page size, 1-100. Default 100. */
    public TickersOptions limit(int limit) {
        this.limit = limit;
        return this;
    }

    /** Add {@code price}, {@code market_cap} and {@code volume_24h} in this currency, such as EUR. */
    public TickersOptions currency(String currency) {
        this.currency = currency;
        return this;
    }

    /** Add {@code prices} for up to 10 currencies. Use currency or currencies, not both. */
    public TickersOptions currencies(String... codes) {
        this.currencies = Arrays.asList(codes);
        return this;
    }

    TickersOptions copy() {
        TickersOptions copy = new TickersOptions();
        copy.start = start;
        copy.limit = limit;
        copy.currency = currency;
        copy.currencies = currencies;
        return copy;
    }
}
