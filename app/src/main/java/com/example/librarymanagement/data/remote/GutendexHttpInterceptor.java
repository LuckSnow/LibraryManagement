package com.example.librarymanagement.data.remote;

import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/** Logs request diagnostics and retries one transient HTTP response for idempotent calls. */
public final class GutendexHttpInterceptor implements Interceptor {
    public static final String LOG_TAG = "BookNest-Gutendex";
    private static final int MAX_TRANSIENT_HTTP_RETRIES = 1;

    private final String userAgent;

    public GutendexHttpInterceptor(String userAgent) {
        this.userAgent = userAgent;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request request = chain.request().newBuilder()
                .header("Accept", "application/json")
                .header("User-Agent", userAgent)
                .build();
        long startedAt = SystemClock.elapsedRealtime();
        Log.i(LOG_TAG, "request " + request.method() + " " + request.url());

        int retryCount = 0;
        while (true) {
            try {
                Response response = chain.proceed(request);
                long elapsedMs = SystemClock.elapsedRealtime() - startedAt;
                if (retryCount < MAX_TRANSIENT_HTTP_RETRIES
                        && isRetryableRequest(request)
                        && isTransientHttpStatus(response.code())
                        && permitsImmediateRetry(response)) {
                    int status = response.code();
                    response.close();
                    retryCount++;
                    Log.w(LOG_TAG, "retry=" + retryCount + " status=" + status
                            + " elapsedMs=" + elapsedMs);
                    continue;
                }
                Log.i(LOG_TAG, "response status=" + response.code()
                        + " elapsedMs=" + elapsedMs + " retries=" + retryCount);
                return response;
            } catch (IOException exception) {
                long elapsedMs = SystemClock.elapsedRealtime() - startedAt;
                Log.w(LOG_TAG, "failure elapsedMs=" + elapsedMs
                        + " exception=" + exception.getClass().getSimpleName());
                throw exception;
            }
        }
    }

    private static boolean isRetryableRequest(Request request) {
        return "GET".equalsIgnoreCase(request.method());
    }

    private static boolean isTransientHttpStatus(int status) {
        return status == 502 || status == 503 || status == 504;
    }

    private static boolean permitsImmediateRetry(Response response) {
        String retryAfter = response.header("Retry-After");
        return retryAfter == null || retryAfter.trim().isEmpty()
                || "0".equals(retryAfter.trim());
    }
}
