package com.example.app.Data.Repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.app.Domain.Model.User;
import com.example.app.Data.Remote.Api.APIClient;
import com.example.app.Data.Remote.Api.AuthApi;
import com.example.app.Data.Remote.Model.ChangePasswordRequest;
import com.example.app.Data.Remote.Model.ForgotPasswordRequest;
import com.example.app.Data.Remote.Model.GoogleLoginRequest;
import com.example.app.Data.Remote.Model.LoginRequest;
import com.example.app.Data.Remote.Model.MessageResponse;
import com.example.app.Data.Remote.Model.RegisterRequest;
import com.example.app.Data.Remote.Model.ResetPasswordRequest;
import com.example.app.Data.Remote.Model.TokenResponse;
import com.example.app.Util.ApiErrorParser;
import com.example.app.Util.NetworkResult;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AuthRepository {
    private final AuthApi authApi;
    private final MutableLiveData<NetworkResult<TokenResponse>> registerData = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<TokenResponse>> loginData = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<String>> forgotPasswordData = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<Void>> resetPasswordData = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<Void>> changePasswordData = new MutableLiveData<>();

    public AuthRepository() {
        authApi = APIClient.getClient().create(AuthApi.class);
    }

    public void register(User user) {
        registerData.setValue(new NetworkResult.Loading<>());
        RegisterRequest req = new RegisterRequest(
                user.getUsername(), user.getEmail(), user.getPassword(), user.getFullName()
        );
        authApi.createUser(req).enqueue(new Callback<TokenResponse>() {
            @Override
            public void onResponse(@NonNull Call<TokenResponse> call, @NonNull Response<TokenResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    registerData.postValue(new NetworkResult.Success<>(response.body()));
                } else {
                    registerData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(@NonNull Call<TokenResponse> call, @NonNull Throwable t) {
                registerData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public LiveData<NetworkResult<TokenResponse>> getRegisterData() {
        return registerData;
    }

    public void resetRegister() {
        registerData.postValue(null);
    }

    public void login(String email, String password) {
        loginData.setValue(new NetworkResult.Loading<>());
        LoginRequest request = new LoginRequest(email, password);
        authApi.login(request).enqueue(new Callback<TokenResponse>() {
            @Override
            public void onResponse(@NonNull Call<TokenResponse> call, @NonNull Response<TokenResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    loginData.postValue(new NetworkResult.Success<>(response.body()));
                } else {
                    loginData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(@NonNull Call<TokenResponse> call, @NonNull Throwable t) {
                loginData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public LiveData<NetworkResult<TokenResponse>> getLoginData() {
        return loginData;
    }

    /** Clear the last login result so a re-observing screen doesn't replay a
     *  stale Success and auto-navigate. Mirrors resetRegister()/resetForgotPassword(). */
    public void resetLogin() {
        loginData.postValue(null);
    }

    /**
     * Exchange a Google ID token for our own JWT. Posts to the same
     * {@link #loginData} stream as email/password login so the UI handles
     * success (save token + navigate) and failure identically.
     */
    public void googleLogin(String idToken) {
        loginData.setValue(new NetworkResult.Loading<>());
        authApi.googleLogin(new GoogleLoginRequest(idToken)).enqueue(new Callback<TokenResponse>() {
            @Override
            public void onResponse(@NonNull Call<TokenResponse> call, @NonNull Response<TokenResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    loginData.postValue(new NetworkResult.Success<>(response.body()));
                } else {
                    loginData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(@NonNull Call<TokenResponse> call, @NonNull Throwable t) {
                loginData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void forgotPassword(String email) {
        forgotPasswordData.setValue(new NetworkResult.Loading<>());
        authApi.forgotPassword(new ForgotPasswordRequest(email)).enqueue(new Callback<MessageResponse>() {
            @Override
            public void onResponse(@NonNull Call<MessageResponse> call, @NonNull Response<MessageResponse> response) {
                if (response.isSuccessful()) {
                    forgotPasswordData.postValue(new NetworkResult.Success<>(email));
                } else {
                    forgotPasswordData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(@NonNull Call<MessageResponse> call, @NonNull Throwable t) {
                forgotPasswordData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void resetForgotPassword() {
        forgotPasswordData.postValue(null);
    }

    public LiveData<NetworkResult<String>> getForgotPasswordData() {
        return forgotPasswordData;
    }

    public void resetPassword(String email, String otp, String newPassword) {
        resetPasswordData.setValue(new NetworkResult.Loading<>());
        authApi.resetPassword(new ResetPasswordRequest(email, otp, newPassword))
                .enqueue(new Callback<MessageResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<MessageResponse> call,
                                           @NonNull Response<MessageResponse> response) {
                        if (response.isSuccessful()) {
                            resetPasswordData.postValue(new NetworkResult.Success<>(null));
                        } else {
                            resetPasswordData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<MessageResponse> call, @NonNull Throwable t) {
                        resetPasswordData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
                    }
                });
    }

    public LiveData<NetworkResult<Void>> getResetPasswordData() {
        return resetPasswordData;
    }

    public void resetResetPassword() {
        resetPasswordData.postValue(null);
    }

    public void changePassword(String currentPassword, String newPassword, String confirmPassword) {
        changePasswordData.setValue(new NetworkResult.Loading<>());
        ChangePasswordRequest req = new ChangePasswordRequest(currentPassword, newPassword, confirmPassword);
        authApi.changePassword(req).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    changePasswordData.postValue(new NetworkResult.Success<>(null));
                } else {
                    changePasswordData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                changePasswordData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public LiveData<NetworkResult<Void>> getChangePasswordData() {
        return changePasswordData;
    }

    public void resetChangePassword() {
        changePasswordData.postValue(null);
    }
}
