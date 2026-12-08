package com.coinlore.cryptoapi;

/** HTTP 503: the data is temporarily unavailable. */
public class DataUnavailableException extends ServerException {
    private static final long serialVersionUID = 1L;

    /** An API error. */
    public DataUnavailableException(int status, String errorCode, String message, String body) {
        super(status, errorCode, message, body);
    }
}
