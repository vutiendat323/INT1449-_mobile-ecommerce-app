package com.example.app.Data.Remote.Api;

import com.example.app.Data.Remote.Model.NotificationListResponse;
import com.example.app.Data.Remote.Model.NotificationPreferences;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.PATCH;
import retrofit2.http.GET;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface NotificationApi {

    @GET("notifications")
    Call<NotificationListResponse> getNotifications(
            @Query("page") int page,
            @Query("limit") int limit
    );

    @PATCH("notifications/{id}/read")
    Call<Void> markRead(@Path("id") long notificationId);

    @PATCH("notifications/read-all")
    Call<Void> markAllRead();

    @GET("notifications/preferences")
    Call<NotificationPreferences> getPreferences();

    @PUT("notifications/preferences")
    Call<NotificationPreferences> updatePreferences(@Body NotificationPreferences prefs);
}
