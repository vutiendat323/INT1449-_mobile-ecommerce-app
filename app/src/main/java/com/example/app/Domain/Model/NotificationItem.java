package com.example.app.Domain.Model;

public class NotificationItem {
    private long id;
    private String title;
    private String message;
    private String type;          // ORDER | PROMO | MESSAGE | SHIPPING | SYSTEM
    private String senderAvatarUrl;
    private String actionLabel;
    private String actionLink;
    private boolean isRead;
    private String createdAt;

    public NotificationItem(long id, String title, String message, String type,
                            String senderAvatarUrl, String actionLabel, String actionLink,
                            boolean isRead, String createdAt) {
        this.id = id;
        this.title = title;
        this.message = message;
        this.type = type;
        this.senderAvatarUrl = senderAvatarUrl;
        this.actionLabel = actionLabel;
        this.actionLink = actionLink;
        this.isRead = isRead;
        this.createdAt = createdAt;
    }

    public long getId()              { return id; }
    public String getTitle()         { return title; }
    public String getMessage()       { return message; }
    public String getType()          { return type; }
    public String getSenderAvatarUrl() { return senderAvatarUrl; }
    public String getActionLabel()   { return actionLabel; }
    public String getActionLink()    { return actionLink; }
    public boolean isRead()          { return isRead; }
    public String getCreatedAt()     { return createdAt; }
    public void setRead(boolean read){ this.isRead = read; }
}
