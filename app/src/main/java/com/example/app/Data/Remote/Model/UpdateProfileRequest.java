package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;

public class UpdateProfileRequest {
    @SerializedName("full_name")
    private final String fullName;
    private final String phone;
    @SerializedName("avatar_url")
    private final String avatarUrl;

    public UpdateProfileRequest(String fullName, String phone, String avatarUrl) {
        this.fullName = fullName;
        this.phone = phone;
        this.avatarUrl = avatarUrl;
    }
}
