package com.coinlore.cryptoapi;

/** HTTP 404: the coin, exchange or sector does not exist, or it has no data for this request (technicals_not_available, forecast_not_available). Check errorCode(). */
public class NotFoundException extends ApiException {
    private static final long serialVersionUID = 1L;

    /** An API error. */
    public NotFoundException(int status, String errorCode, String message, String body) {
        super(status, errorCode, message, body);
    }
}
