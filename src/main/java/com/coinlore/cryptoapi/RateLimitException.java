package com.coinlore.cryptoapi;

/** HTTP 429: too many requests. */
public class RateLimitException extends ApiException {
    private static final long serialVersionUID = 1L;

    /** An API error. */
    public RateLimitException(int status, String errorCode, String message, String body) {
        super(status, errorCode, message, body);
    }
}
