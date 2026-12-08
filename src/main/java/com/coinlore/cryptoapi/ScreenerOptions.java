package com.coinlore.cryptoapi;

/** Filters of {@link Coinlore#screener} and {@link Coinlore#iterScreener}. Bounds are inclusive. */
public final class ScreenerOptions {
    Double minRsi;
    Double maxRsi;
    Double minVolume;
    Double minMarketCap;
    String category;
    String rating;
    String sort;
    String order;
    int start;
    Integer limit;

    /** Minimum daily RSI(14). */
    public ScreenerOptions minRsi(double value) {
        this.minRsi = value;
        return this;
    }

    /** Maximum daily RSI(14). */
    public ScreenerOptions maxRsi(double value) {
        this.maxRsi = value;
        return this;
    }

    /** Minimum 24-hour volume in USD. */
    public ScreenerOptions minVolume(double value) {
        this.minVolume = value;
        return this;
    }

    /** Minimum market cap in USD. */
    public ScreenerOptions minMarketCap(double value) {
        this.minMarketCap = value;
        return this;
    }

    /** A sector ID from {@link Coinlore#sectors()}. */
    public ScreenerOptions category(String category) {
        this.category = category;
        return this;
    }

    /** {@code bullish}, {@code bearish}, or an exact daily rating such as {@code neutral}. */
    public ScreenerOptions rating(String rating) {
        this.rating = rating;
        return this;
    }

    /** {@code market_cap} (default), {@code volume}, {@code volume_change} or {@code rsi}. */
    public ScreenerOptions sort(String sort) {
        this.sort = sort;
        return this;
    }

    /** {@code desc} (default) or {@code asc}. */
    public ScreenerOptions order(String order) {
        this.order = order;
        return this;
    }

    /** Offset of the first result. Default 0. */
    public ScreenerOptions start(int start) {
        this.start = start;
        return this;
    }

    /** Page size. Default 20; {@link Coinlore#iterScreener} defaults to 100. */
    public ScreenerOptions limit(int limit) {
        this.limit = limit;
        return this;
    }

    ScreenerOptions copy() {
        ScreenerOptions copy = new ScreenerOptions();
        copy.minRsi = minRsi;
        copy.maxRsi = maxRsi;
        copy.minVolume = minVolume;
        copy.minMarketCap = minMarketCap;
        copy.category = category;
        copy.rating = rating;
        copy.sort = sort;
        copy.order = order;
        copy.start = start;
        copy.limit = limit;
        return copy;
    }
}
