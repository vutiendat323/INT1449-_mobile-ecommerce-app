package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;

public class UserProfileResponse {
    private int id;
    private String username;
    private String email;
    @SerializedName("full_name")
    private String fullName;
    private String phone;
    @SerializedName("avatar_url")
    private String avatarUrl;
    @SerializedName("is_active")
    private boolean isActive;

    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getPhone() { return phone; }
    public String getAvatarUrl() { return avatarUrl; }
    public boolean isActive() { return isActive; }
}
