package com.example.app.Data.Remote.Api;

import com.example.app.Data.Remote.Model.ChangePasswordRequest;
import com.example.app.Data.Remote.Model.CloudinarySignatureResponse;
import com.example.app.Data.Remote.Model.ForgotPasswordRequest;
import com.example.app.Data.Remote.Model.GoogleLoginRequest;
import com.example.app.Data.Remote.Model.LoginRequest;
import com.example.app.Data.Remote.Model.MessageResponse;
import com.example.app.Data.Remote.Model.RegisterRequest;
import com.example.app.Data.Remote.Model.ResetPasswordRequest;
import com.example.app.Data.Remote.Model.TokenResponse;
import com.example.app.Data.Remote.Model.UpdateProfileRequest;
import com.example.app.Data.Remote.Model.UserProfileResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Query;

public interface AuthApi {
    @POST("auth/register")
    Call<TokenResponse> createUser(@Body RegisterRequest request);

    @POST("auth/login")
    Call<TokenResponse> login(@Body LoginRequest request);

    @POST("auth/google")
    Call<TokenResponse> googleLogin(@Body GoogleLoginRequest request);

    @POST("auth/forgot-password")
    Call<MessageResponse> forgotPassword(@Body ForgotPasswordRequest request);

    @POST("auth/reset-password")
    Call<MessageResponse> resetPassword(@Body ResetPasswordRequest request);

    @GET("auth/me")
    Call<UserProfileResponse> getMe();

    @PUT("auth/me/password")
    Call<Void> changePassword(@Body ChangePasswordRequest request);

    @PUT("auth/me")
    Call<UserProfileResponse> updateProfile(@Body UpdateProfileRequest request);

    @GET("cloudinary/signature")
    Call<CloudinarySignatureResponse> getCloudinarySignature(@Query("folder") String folder);
}
