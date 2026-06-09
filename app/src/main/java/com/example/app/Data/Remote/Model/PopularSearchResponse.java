package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;

public class PopularSearchResponse {
    private String keyword;
    private String count;
    private String badge;
    @SerializedName("image_url")
    private String imageUrl;

    public String getKeyword()  { return keyword; }
    public String getCount()    { return count; }
    public String getBadge()    { return badge; }
    public String getImageUrl() { return imageUrl; }
}
