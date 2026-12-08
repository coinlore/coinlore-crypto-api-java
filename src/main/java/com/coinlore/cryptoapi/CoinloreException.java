package com.coinlore.cryptoapi;

/** Base class for every exception this library throws. */
public class CoinloreException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /** An exception with a message. */
    public CoinloreException(String message) {
        super(message);
    }

    /** An exception with a message and a cause. */
    public CoinloreException(String message, Throwable cause) {
        super(message, cause);
    }
}
