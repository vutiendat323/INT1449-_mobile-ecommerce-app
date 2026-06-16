package com.example.app.ViewModel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.app.Domain.Model.User;
import com.example.app.Data.Remote.Model.TokenResponse;
import com.example.app.Data.Repository.AuthRepository;
import com.example.app.Util.NetworkResult;

public class AuthViewModel extends ViewModel {

    private final AuthRepository authRepository;
    private final LiveData<NetworkResult<TokenResponse>> _registerData;
    private final LiveData<NetworkResult<TokenResponse>> _loginData;
    private final LiveData<NetworkResult<String>> _forgotPasswordData;
    private final LiveData<NetworkResult<Void>> _resetPasswordData;

    public AuthViewModel() {
        this.authRepository = new AuthRepository();
        _registerData = authRepository.getRegisterData();
        _loginData = authRepository.getLoginData();
        _forgotPasswordData = authRepository.getForgotPasswordData();
        _resetPasswordData = authRepository.getResetPasswordData();
    }

    public void register(User user) {
        authRepository.register(user);
    }

    public LiveData<NetworkResult<TokenResponse>> getRegisterData() {
        return _registerData;
    }

    public void resetRegister() {
        authRepository.resetRegister();
    }

    public void login(String email, String password) {
        authRepository.login(email, password);
    }

    public LiveData<NetworkResult<TokenResponse>> getLoginData() {
        return _loginData;
    }

    public void googleLogin(String idToken) {
        authRepository.googleLogin(idToken);
    }

    public void resetLogin() {
        authRepository.resetLogin();
    }

    public void forgotPassword(String email) {
        authRepository.forgotPassword(email);
    }

    public void resetForgotPassword() {
        authRepository.resetForgotPassword();
    }

    public LiveData<NetworkResult<String>> getForgotPasswordData() {
        return _forgotPasswordData;
    }

    public void resetPassword(String email, String otp, String newPassword) {
        authRepository.resetPassword(email, otp, newPassword);
    }

    public LiveData<NetworkResult<Void>> getResetPasswordData() {
        return _resetPasswordData;
    }

    public void resetResetPassword() {
        authRepository.resetResetPassword();
    }

    public void changePassword(String currentPassword, String newPassword, String confirmPassword) {
        authRepository.changePassword(currentPassword, newPassword, confirmPassword);
    }

    public LiveData<NetworkResult<Void>> getChangePasswordData() {
        return authRepository.getChangePasswordData();
    }

    public void resetChangePassword() {
        authRepository.resetChangePassword();
    }
}
