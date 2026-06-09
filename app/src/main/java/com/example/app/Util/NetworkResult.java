package com.example.app.Util;

public abstract class NetworkResult<T> {

    private final T data;
    private final String message;

    private NetworkResult(T data, String message) {
        this.data = data;
        this.message = message;
    }

    public T getData() {
        return data;
    }

    /** Returns data, or fallback if data is null. Use this to avoid NPE on .getData(). */
    public T getDataOr(T fallback) {
        return data != null ? data : fallback;
    }

    public boolean hasData() {
        return data != null;
    }

    public String getMessage() {
        return message;
    }

    public static final class Success<T> extends NetworkResult<T> {
        public Success(T data) {
            super(data, null);
        }
    }

    public static final class Error<T> extends NetworkResult<T> {
        public Error(String message, T data) {
            super(data, message);
        }
    }

    public static final class Loading<T> extends NetworkResult<T> {
        public Loading() {
            super(null, null);
        }
    }
}
