package com.example.app.Data.Repository;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.MutableLiveData;

import com.example.app.Data.Remote.Api.APIClient;
import com.example.app.Data.Remote.Api.AuthApi;
import com.example.app.Data.Remote.Model.CloudinarySignatureResponse;
import com.example.app.Data.Remote.Model.UpdateProfileRequest;
import com.example.app.Data.Remote.Model.UserProfileResponse;
import com.example.app.Domain.Model.User;
import com.example.app.Util.ApiErrorParser;
import com.example.app.Util.NetworkResult;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AccountRepository {
    private final AuthApi authApi;
    private final MutableLiveData<NetworkResult<User>> profileData = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<User>> updateProfileData = new MutableLiveData<>();

    public AccountRepository() {
        authApi = APIClient.getClient().create(AuthApi.class);
    }

    public MutableLiveData<NetworkResult<User>> getProfileData() {
        return profileData;
    }

    public void getUserProfile() {
        profileData.postValue(new NetworkResult.Loading<>());
        authApi.getMe().enqueue(new Callback<UserProfileResponse>() {
            @Override
            public void onResponse(Call<UserProfileResponse> call, Response<UserProfileResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    UserProfileResponse r = response.body();
                    User user = new User(r.getUsername(), r.getEmail(), "", r.getAvatarUrl());
                    user.setFullName(r.getFullName());
                    user.setPhone(r.getPhone());
                    profileData.postValue(new NetworkResult.Success<>(user));
                } else {
                    profileData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<UserProfileResponse> call, Throwable t) {
                profileData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void updateProfile(String fullName, String phone, String avatarUrl) {
        updateProfileData.postValue(new NetworkResult.Loading<>());
        authApi.updateProfile(new UpdateProfileRequest(fullName, phone, avatarUrl))
                .enqueue(new Callback<UserProfileResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<UserProfileResponse> call, @NonNull Response<UserProfileResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            UserProfileResponse r = response.body();
                            User user = new User(r.getUsername(), r.getEmail(), "", r.getAvatarUrl());
                            user.setFullName(r.getFullName());
                            user.setPhone(r.getPhone());
                            profileData.postValue(new NetworkResult.Success<>(user));
                            updateProfileData.postValue(new NetworkResult.Success<>(user));
                        } else {
                            updateProfileData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<UserProfileResponse> call, @NonNull Throwable t) {
                        updateProfileData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
                    }
                });
    }

    public MutableLiveData<NetworkResult<User>> getUpdateProfileData() {
        return updateProfileData;
    }

    public void resetUpdateProfile() {
        updateProfileData.postValue(null);
    }

    public void uploadAvatarThenSave(Context context, Uri imageUri, String fullName, String phone) {
        updateProfileData.postValue(new NetworkResult.Loading<>());
        authApi.getCloudinarySignature("kutuku/avatars").enqueue(new Callback<CloudinarySignatureResponse>() {
            @Override
            public void onResponse(@NonNull Call<CloudinarySignatureResponse> call,
                                   @NonNull Response<CloudinarySignatureResponse> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    updateProfileData.postValue(new NetworkResult.Error<>("Không thể lấy upload signature", null));
                    return;
                }
                CloudinarySignatureResponse sig = response.body();
                new Thread(() -> uploadToCloudinary(context, imageUri, sig, fullName, phone)).start();
            }

            @Override
            public void onFailure(@NonNull Call<CloudinarySignatureResponse> call, @NonNull Throwable t) {
                updateProfileData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    private void uploadToCloudinary(Context context, Uri imageUri,
                                    CloudinarySignatureResponse sig,
                                    String fullName, String phone) {
        try {
            byte[] bytes = readBytes(context, imageUri);
            String mime = context.getContentResolver().getType(imageUri);
            if (mime == null) mime = "image/jpeg";

            RequestBody filePart = RequestBody.create(bytes, MediaType.parse(mime));
            MultipartBody body = new MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("file", "avatar.jpg", filePart)
                    .addFormDataPart("signature",  sig.getSignature())
                    .addFormDataPart("timestamp",  String.valueOf(sig.getTimestamp()))
                    .addFormDataPart("api_key",    sig.getApiKey())
                    .addFormDataPart("folder",     sig.getFolder())
                    .addFormDataPart("eager",      sig.getEager())
                    .addFormDataPart("eager_async","false")
                    .build();

            okhttp3.Response cloudResp = new OkHttpClient().newCall(
                    new Request.Builder().url(sig.getUploadUrl()).post(body).build()
            ).execute();

            if (cloudResp.isSuccessful() && cloudResp.body() != null) {
                String secureUrl = new JSONObject(cloudResp.body().string()).getString("secure_url");
                updateProfile(fullName, phone, secureUrl);
            } else {
                updateProfileData.postValue(new NetworkResult.Error<>("Upload ảnh thất bại", null));
            }
        } catch (Exception e) {
            updateProfileData.postValue(new NetworkResult.Error<>(
                    e.getMessage() != null ? e.getMessage() : "Lỗi upload ảnh", null));
        }
    }

    private byte[] readBytes(Context context, Uri uri) throws Exception {
        try (InputStream in = context.getContentResolver().openInputStream(uri);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int len;
            while ((len = in.read(buf)) != -1) out.write(buf, 0, len);
            return out.toByteArray();
        }
    }
}
