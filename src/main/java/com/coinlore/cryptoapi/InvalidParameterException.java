package com.coinlore.cryptoapi;

/** HTTP 400: a parameter was missing or invalid. */
public class InvalidParameterException extends ApiException {
    private static final long serialVersionUID = 1L;

    /** An API error. */
    public InvalidParameterException(int status, String errorCode, String message, String body) {
        super(status, errorCode, message, body);
    }
}
