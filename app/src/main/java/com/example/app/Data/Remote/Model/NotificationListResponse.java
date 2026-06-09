package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class NotificationListResponse {
    @SerializedName("items")        private List<NotificationResponse> items;
    @SerializedName("total")        private int total;
    @SerializedName("unread_count") private int unreadCount;
    @SerializedName("page")         private int page;
    @SerializedName("limit")        private int limit;

    public List<NotificationResponse> getItems()  { return items; }
    public int getTotal()       { return total; }
    public int getUnreadCount() { return unreadCount; }
    public int getPage()        { return page; }
    public int getLimit()       { return limit; }
}
