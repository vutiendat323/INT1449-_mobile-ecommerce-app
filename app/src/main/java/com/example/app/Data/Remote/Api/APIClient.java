package com.example.app.Data.Remote.Api;

import android.content.Context;

import com.example.app.BuildConfig;
import com.example.app.Data.Remote.Model.TokenResponse;
import com.example.app.Util.RetryInterceptor;
import com.example.app.Util.TokenManager;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class APIClient {
    // Build-type driven (debug → local emulator loopback, release → production HTTPS).
    public static final String BASE_URL = BuildConfig.API_BASE_URL;

    private static Retrofit retrofit = null;
    private static volatile String authToken = null;
    private static Context appContext = null;

    /** Capture the application context once so the 401 authenticator can read/persist tokens. */
    public static void init(Context context) {
        if (appContext == null && context != null) {
            appContext = context.getApplicationContext();
        }
    }

    public static void setToken(String token) {
        authToken = token;
        retrofit = null;
    }

    public static void clearToken() {
        authToken = null;
        retrofit = null;
    }

    public static Retrofit getClient() {
        if (retrofit == null) {
            // Logging: BODY only in DEBUG, OFF in RELEASE to avoid leaking token/PII into logcat.
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(BuildConfig.DEBUG
                    ? HttpLoggingInterceptor.Level.BODY
                    : HttpLoggingInterceptor.Level.NONE);
            logging.redactHeader("Authorization");
            logging.redactHeader("Cookie");

            OkHttpClient.Builder httpClient = new OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    .writeTimeout(30, TimeUnit.SECONDS)
                    // Auth header interceptor runs first so the token is present before retry/logging
                    .addInterceptor(chain -> {
                        Request.Builder builder = chain.request().newBuilder()
                                .addHeader("Content-Type", "application/json");
                        if (authToken != null && !authToken.isEmpty()) {
                            builder.addHeader("Authorization", "Bearer " + authToken);
                        }
                        return chain.proceed(builder.build());
                    })
                    // On 401, transparently refresh the access token via the refresh token and retry ONCE.
                    .authenticator((route, response) -> {
                        if (responseCount(response) >= 2) return null;   // already retried once -> give up
                        if (appContext == null) return null;
                        String refresh = TokenManager.getRefreshToken(appContext);
                        if (refresh == null || refresh.isEmpty()) return null;

                        TokenResponse fresh = AuthRefresher.refreshSync(refresh);
                        if (fresh == null || fresh.getAccessToken() == null) {
                            // Refresh failed -> drop tokens so the app falls back to the login screen.
                            TokenManager.clearToken(appContext);
                            authToken = null;
                            return null;
                        }
                        TokenManager.saveTokens(appContext, fresh.getAccessToken(), fresh.getRefreshToken());
                        authToken = fresh.getAccessToken();
                        return response.request().newBuilder()
                                .header("Authorization", "Bearer " + fresh.getAccessToken())
                                .build();
                    })
                    // Retry interceptor: 3 attempts with exponential back-off (1s / 2s / 4s)
                    .addInterceptor(new RetryInterceptor())
                    .addInterceptor(logging);

            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .addConverterFactory(GsonConverterFactory.create())
                    .client(httpClient.build())
                    .build();
        }
        return retrofit;
    }

    /** Number of responses in the chain — guards against infinite refresh loops. */
    private static int responseCount(Response response) {
        int count = 1;
        while ((response = response.priorResponse()) != null) count++;
        return count;
    }
}
