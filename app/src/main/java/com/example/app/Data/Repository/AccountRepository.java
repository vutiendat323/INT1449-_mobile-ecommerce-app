package com.example.app.Data.Repository;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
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
import java.util.concurrent.TimeUnit;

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
            // Downscale + JPEG-compress the avatar so the upload is small (a few
            // tens of KB) — full-resolution photos over the emulator/mobile network
            // routinely exceed the default 10s socket timeout ("timeout" error).
            byte[] bytes = compressAvatar(context, imageUri);

            RequestBody filePart = RequestBody.create(bytes, MediaType.parse("image/jpeg"));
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

            // Generous timeouts for the image upload (the shared Retrofit client's
            // defaults are tuned for small JSON calls).
            OkHttpClient uploadClient = new OkHttpClient.Builder()
                    .connectTimeout(30, TimeUnit.SECONDS)
                    .writeTimeout(60, TimeUnit.SECONDS)
                    .readTimeout(60, TimeUnit.SECONDS)
                    .build();
            okhttp3.Response cloudResp = uploadClient.newCall(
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

    /**
     * Decode, downsample and JPEG-compress the picked image into a small avatar
     * (max edge 512px, quality 85). Keeps uploads to a few tens of KB.
     */
    private byte[] compressAvatar(Context context, Uri uri) throws Exception {
        final int MAX_EDGE = 512;

        // Pass 1: read bounds only to compute a power-of-two downsample factor.
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        int longest = Math.max(bounds.outWidth, bounds.outHeight);
        while (longest / sample > MAX_EDGE * 2) sample *= 2;

        // Pass 2: decode at the reduced sample size.
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap decoded;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            decoded = BitmapFactory.decodeStream(in, null, opts);
        }
        if (decoded == null) {
            // Fall back to the raw bytes if decoding fails for any reason.
            return readBytes(context, uri);
        }

        // Scale the longest edge down to MAX_EDGE, preserving aspect ratio.
        int w = decoded.getWidth(), h = decoded.getHeight();
        int longestNow = Math.max(w, h);
        Bitmap scaled = decoded;
        if (longestNow > MAX_EDGE) {
            float ratio = (float) MAX_EDGE / longestNow;
            scaled = Bitmap.createScaledBitmap(
                    decoded, Math.round(w * ratio), Math.round(h * ratio), true);
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, out);
        if (scaled != decoded) scaled.recycle();
        decoded.recycle();
        return out.toByteArray();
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
