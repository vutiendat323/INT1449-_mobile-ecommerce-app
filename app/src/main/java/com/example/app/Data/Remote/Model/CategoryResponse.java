package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;

public class CategoryResponse {
    private long id;
    private String name;
    @SerializedName("icon_url")
    private String iconUrl;
    @SerializedName("image_url")
    private String imageUrl;
    @SerializedName("product_count")
    private int productCount;

    public long getId() { return id; }
    public String getName() { return name; }
    public String getIconUrl() { return iconUrl; }
    public String getImageUrl() { return imageUrl; }
    public int getProductCount() { return productCount; }
}
