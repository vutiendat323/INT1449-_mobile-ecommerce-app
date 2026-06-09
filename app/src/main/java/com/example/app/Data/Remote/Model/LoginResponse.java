package com.example.app.Data.Remote.Model;


public class LoginResponse {
    private boolean success;
    private String token;
    private String error;

    public LoginResponse(boolean success, String token, String error) {
        this.success = success;
        this.token = token;
        this.error = error;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    @Override
    public String toString() {
        return "LoginResponse{" +
                "success=" + success +
                ", token='" + token + '\'' +
                ", error='" + error + '\'' +
                '}';
    }
}
