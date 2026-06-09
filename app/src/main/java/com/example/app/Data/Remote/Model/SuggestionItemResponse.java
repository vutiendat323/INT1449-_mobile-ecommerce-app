package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;

public class SuggestionItemResponse {
    @SerializedName("id")        private long id;
    @SerializedName("title")     private String title;
    @SerializedName("price")     private float price;
    @SerializedName("old_price") private Float oldPrice;
    @SerializedName("image_url") private String imageUrl;

    public long getId()        { return id; }
    public String getTitle()   { return title; }
    public float getPrice()    { return price; }
    public Float getOldPrice() { return oldPrice; }
    public String getImageUrl(){ return imageUrl; }
}
