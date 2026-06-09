package com.example.app.Util;

import android.util.Log;

import org.json.JSONObject;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import retrofit2.Response;

/**
 * Centralised error parser for all Repository classes.
 *
 * Replaces the scattered `t.getMessage()`, `response.message()`, and duplicated
 * `parseError()` methods across repositories with consistent, human-readable messages.
 *
 * Usage:
 *   // HTTP error (non-2xx)
 *   ApiErrorParser.fromResponse(response)
 *
 *   // Network / IO exception in onFailure
 *   ApiErrorParser.fromThrowable(t)
 */
public final class ApiErrorParser {

    private static final String TAG = "ApiErrorParser";

    private ApiErrorParser() {}

    // ── HTTP error → message ──────────────────────────────────────────────────

    /**
     * Parses the error body from a non-successful Retrofit response.
     * Backend format: {"success":false, "code":"...", "message":"..."}
     *                 or FastAPI validation: {"detail":"..."}
     */
    public static String fromResponse(Response<?> response) {
        if (response == null) return "Unknown error";

        // Try to parse structured JSON error body first
        try {
            if (response.errorBody() != null) {
                String body = response.errorBody().string();
                if (body != null && !body.isEmpty()) {
                    JSONObject json = new JSONObject(body);
                    if (json.has("message") && !json.isNull("message")) {
                        return json.getString("message");
                    }
                    if (json.has("detail") && !json.isNull("detail")) {
                        return json.getString("detail");
                    }
                    if (json.has("code") && !json.isNull("code")) {
                        return json.getString("code");
                    }
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to parse error body", e);
        }

        // Fall back to HTTP status code description
        return httpStatusMessage(response.code());
    }

    // ── Network exception → message ───────────────────────────────────────────

    /**
     * Maps a network-layer Throwable (from onFailure) to a human-readable message.
     * Avoids exposing raw Java exception class names to the user.
     */
    public static String fromThrowable(Throwable t) {
        if (t == null) return "Unknown error";

        // Walk the cause chain to find the root exception type
        Throwable cause = t;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }

        if (cause instanceof UnknownHostException) {
            return "No internet connection. Please check your network.";
        }
        if (cause instanceof SocketTimeoutException) {
            return "Connection timed out. Please try again.";
        }
        if (cause instanceof ConnectException) {
            return "Could not reach the server. Please try again.";
        }

        // Log full message for debugging; surface a clean message to the user
        Log.w(TAG, "Network failure: " + t.getMessage());
        return "Network error. Please try again.";
    }

    // ── Combined convenience ──────────────────────────────────────────────────

    /**
     * Convenience: picks the right parser based on whether we have a response or not.
     * Pass response=null when there is no HTTP response (pure network failure).
     */
    public static String parse(Response<?> response, Throwable t) {
        if (response != null) return fromResponse(response);
        if (t != null) return fromThrowable(t);
        return "Unknown error";
    }

    // ── HTTP status code fallbacks ─────────────────────────────────────────────

    private static String httpStatusMessage(int code) {
        switch (code) {
            case 400: return "Invalid request. Please check your input.";
            case 401: return "Session expired. Please log in again.";
            case 403: return "You don't have permission for this action.";
            case 404: return "Resource not found.";
            case 409: return "Conflict — this action could not be completed.";
            case 422: return "Invalid data. Please check your input.";
            case 429: return "Too many requests. Please wait a moment.";
            case 500: return "Server error. Please try again later.";
            case 502:
            case 503:
            case 504: return "Service unavailable. Please try again later.";
            default:  return "Error " + code + ". Please try again.";
        }
    }
}
