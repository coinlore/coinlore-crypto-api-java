package com.coinlore.cryptoapi;

/**
 * A v2 API response: the route's {@link #data()} and its {@link #meta()}, such as sync
 * times and pagination.
 */
public final class ApiResponse {
    private final Json json;

    ApiResponse(Json json) {
        this.json = json;
    }

    /** The route's data: an object or an array. */
    public Json data() {
        return json.get("data");
    }

    /** The route's metadata, or a missing value when the route has none. */
    public Json meta() {
        return json.get("meta");
    }

    /** The whole response. */
    public Json json() {
        return json;
    }

    /** The response as JSON text. */
    @Override
    public String toString() {
        return json.toString();
    }
}
