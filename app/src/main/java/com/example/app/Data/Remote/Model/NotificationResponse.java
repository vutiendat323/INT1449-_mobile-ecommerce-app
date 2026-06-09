package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;

public class NotificationResponse {
    @SerializedName("id")                 private long id;
    @SerializedName("title")              private String title;
    @SerializedName("message")            private String message;
    @SerializedName("type")               private String type;
    @SerializedName("sender_avatar_url")  private String senderAvatarUrl;
    @SerializedName("action_label")       private String actionLabel;
    @SerializedName("action_link")        private String actionLink;
    @SerializedName("is_read")            private boolean isRead;
    @SerializedName("created_at")         private String createdAt;

    public long getId()             { return id; }
    public String getTitle()        { return title; }
    public String getMessage()      { return message; }
    public String getType()         { return type; }
    public String getSenderAvatarUrl() { return senderAvatarUrl; }
    public String getActionLabel()  { return actionLabel; }
    public String getActionLink()   { return actionLink; }
    public boolean isRead()         { return isRead; }
    public String getCreatedAt()    { return createdAt; }
}
