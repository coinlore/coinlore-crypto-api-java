package com.coinlore.cryptoapi;

/** HTTP 5xx: the API failed to answer the request. */
public class ServerException extends ApiException {
    private static final long serialVersionUID = 1L;

    /** An API error. */
    public ServerException(int status, String errorCode, String message, String body) {
        super(status, errorCode, message, body);
    }
}
