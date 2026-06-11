package com.example.app.Data.Remote.Api;

import com.example.app.Data.Remote.Model.TokenResponse;
import com.google.gson.Gson;

import java.io.IOException;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Synchronous token refresh using a BARE OkHttpClient (no auth interceptor / no
 * authenticator) so it can never recurse back into the 401 refresh flow.
 */
final class AuthRefresher {
    private AuthRefresher() {}

    private static final OkHttpClient BARE = new OkHttpClient();
    private static final Gson GSON = new Gson();
    private static final MediaType JSON = MediaType.parse("application/json");

    static TokenResponse refreshSync(String refreshToken) {
        try {
            java.util.Map<String, String> payload = new java.util.HashMap<>();
            payload.put("refresh_token", refreshToken);
            String body = GSON.toJson(payload);
            Request req = new Request.Builder()
                    .url(APIClient.BASE_URL + "auth/refresh")
                    .post(RequestBody.create(JSON, body))
                    .build();
            try (Response resp = BARE.newCall(req).execute()) {
                if (!resp.isSuccessful() || resp.body() == null) return null;
                return GSON.fromJson(resp.body().string(), TokenResponse.class);
            }
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}
