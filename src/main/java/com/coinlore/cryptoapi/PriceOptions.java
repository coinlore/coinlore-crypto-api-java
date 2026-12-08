package com.coinlore.cryptoapi;

import java.util.Arrays;
import java.util.List;

/** Options of {@link Coinlore#price(List, PriceOptions)}. */
public final class PriceOptions {
    List<String> vs = List.of();
    List<String> include = List.of();

    /** Up to 10 currency codes, default USD. {@code btc} is supported. */
    public PriceOptions vs(String... codes) {
        this.vs = Arrays.asList(codes);
        return this;
    }

    /** Any of {@code market_cap}, {@code volume_24h} and {@code change_24h}. */
    public PriceOptions include(String... fields) {
        this.include = Arrays.asList(fields);
        return this;
    }
}
