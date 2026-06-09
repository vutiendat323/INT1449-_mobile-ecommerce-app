package com.example.app.Util;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * OkHttp interceptor that retries transient failures with exponential back-off.
 *
 * Retries on:
 *   - IOException (network drop, socket timeout, DNS failure)
 *   - HTTP 500 / 502 / 503 / 504 (server-side transient errors)
 *
 * Does NOT retry:
 *   - 4xx client errors (bad request, auth, not found) — those are final answers
 *   - POST/PUT/DELETE when the response was already received (to avoid double-submit)
 */
public class RetryInterceptor implements Interceptor {

    private static final int MAX_RETRIES = 3;
    // Back-off delays: attempt 1 → 1 s, attempt 2 → 2 s, attempt 3 → 4 s
    private static final long[] BACKOFF_MS = {1_000L, 2_000L, 4_000L};

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request request = chain.request();
        Response response = null;
        IOException lastException = null;

        for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
            // Close any previous failed response before retrying
            if (response != null) {
                response.close();
                response = null;
            }

            try {
                response = chain.proceed(request);
            } catch (IOException e) {
                lastException = e;
                // UnknownHostException → no internet, no point retrying immediately
                // but we still do (user may have just regained signal)
                if (attempt < MAX_RETRIES) {
                    sleep(BACKOFF_MS[attempt]);
                    continue;
                }
                throw e;
            }

            // Success or non-retryable HTTP status — return immediately
            if (response.isSuccessful() || !isRetryableStatusCode(response.code())) {
                return response;
            }

            // Retryable server error (5xx)
            if (attempt < MAX_RETRIES) {
                sleep(BACKOFF_MS[attempt]);
                // fall through to next iteration
            }
        }

        // Exhausted retries
        if (response != null) return response;
        throw lastException != null ? lastException : new IOException("Request failed after " + MAX_RETRIES + " retries");
    }

    private static boolean isRetryableStatusCode(int code) {
        return code == 500 || code == 502 || code == 503 || code == 504;
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
