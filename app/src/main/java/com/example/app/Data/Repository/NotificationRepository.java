package com.example.app.Data.Repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.app.Data.Remote.Api.APIClient;
import com.example.app.Data.Remote.Api.NotificationApi;
import com.example.app.Data.Remote.Model.NotificationListResponse;
import com.example.app.Data.Remote.Model.NotificationPreferences;
import com.example.app.Util.ApiErrorParser;
import com.example.app.Util.NetworkResult;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NotificationRepository {

    private final NotificationApi api;
    private final MutableLiveData<NetworkResult<NotificationListResponse>> listData =
            new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<Void>> actionStatus =
            new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<NotificationPreferences>> preferencesData =
            new MutableLiveData<>();

    public NotificationRepository() {
        api = APIClient.getClient().create(NotificationApi.class);
    }

    public void loadNotifications(int page, int limit) {
        listData.setValue(new NetworkResult.Loading<>());
        api.getNotifications(page, limit).enqueue(new Callback<NotificationListResponse>() {
            @Override
            public void onResponse(@NonNull Call<NotificationListResponse> call,
                                   @NonNull Response<NotificationListResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    listData.postValue(new NetworkResult.Success<>(response.body()));
                } else {
                    listData.postValue(new NetworkResult.Error<>(
                            ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(@NonNull Call<NotificationListResponse> call,
                                  @NonNull Throwable t) {
                listData.postValue(new NetworkResult.Error<>(
                        ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void markRead(long notificationId) {
        api.markRead(notificationId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call,
                                   @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    actionStatus.postValue(new NetworkResult.Success<>(null));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) { }
        });
    }

    public void markAllRead() {
        api.markAllRead().enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call,
                                   @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    actionStatus.postValue(new NetworkResult.Success<>(null));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) { }
        });
    }

    public LiveData<NetworkResult<NotificationListResponse>> getListData() {
        return listData;
    }

    // ── Notification preferences ──────────────────────────────────────────────

    public void loadPreferences() {
        preferencesData.setValue(new NetworkResult.Loading<>());
        api.getPreferences().enqueue(new Callback<NotificationPreferences>() {
            @Override
            public void onResponse(@NonNull Call<NotificationPreferences> call,
                                   @NonNull Response<NotificationPreferences> response) {
                if (response.isSuccessful() && response.body() != null) {
                    preferencesData.postValue(new NetworkResult.Success<>(response.body()));
                } else {
                    preferencesData.postValue(new NetworkResult.Error<>(
                            ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(@NonNull Call<NotificationPreferences> call,
                                  @NonNull Throwable t) {
                preferencesData.postValue(new NetworkResult.Error<>(
                        ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void savePreferences(NotificationPreferences prefs) {
        api.updatePreferences(prefs).enqueue(new Callback<NotificationPreferences>() {
            @Override
            public void onResponse(@NonNull Call<NotificationPreferences> call,
                                   @NonNull Response<NotificationPreferences> response) {
                if (response.isSuccessful() && response.body() != null) {
                    preferencesData.postValue(new NetworkResult.Success<>(response.body()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<NotificationPreferences> call,
                                  @NonNull Throwable t) { }
        });
    }

    public LiveData<NetworkResult<NotificationPreferences>> getPreferencesData() {
        return preferencesData;
    }
}
