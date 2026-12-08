package com.coinlore.cryptoapi;

/** The API could not be reached, or it did not answer in time. Network errors are retried first. */
public class ConnectionException extends CoinloreException {
    private static final long serialVersionUID = 1L;
    private final boolean timeout;

    /** A connection failure. */
    public ConnectionException(String message, Throwable cause, boolean timeout) {
        super(message, cause);
        this.timeout = timeout;
    }

    /** Whether the request ran out of time. */
    public boolean isTimeout() {
        return timeout;
    }
}
