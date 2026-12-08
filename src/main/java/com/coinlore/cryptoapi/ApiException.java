package com.coinlore.cryptoapi;

/**
 * The API answered with an error status. {@link #errorCode()} is the API's error code,
 * such as {@code coin_not_found}, or {@code null} when the response had no error body.
 */
public class ApiException extends CoinloreException {
    private static final long serialVersionUID = 1L;
    private final int status;
    private final String errorCode;
    private final String body;

    /** An API error. */
    public ApiException(int status, String errorCode, String message, String body) {
        super(errorCode != null ? status + " " + errorCode + ": " + message : status + ": " + message);
        this.status = status;
        this.errorCode = errorCode;
        this.body = body;
    }

    /** The HTTP status, such as 404. */
    public int status() {
        return status;
    }

    /** The API's error code, such as {@code coin_not_found}, or {@code null}. */
    public String errorCode() {
        return errorCode;
    }

    /** The raw response body. */
    public String body() {
        return body;
    }

    static ApiException of(int status, String errorCode, String message, String body) {
        switch (status) {
            case 400: return new InvalidParameterException(status, errorCode, message, body);
            case 404: return new NotFoundException(status, errorCode, message, body);
            case 429: return new RateLimitException(status, errorCode, message, body);
            case 503: return new DataUnavailableException(status, errorCode, message, body);
            default:
                return status >= 500
                    ? new ServerException(status, errorCode, message, body)
                    : new ApiException(status, errorCode, message, body);
        }
    }
}
