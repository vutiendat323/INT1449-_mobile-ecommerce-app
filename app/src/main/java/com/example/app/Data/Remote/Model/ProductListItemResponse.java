package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;

public class ProductListItemResponse {
    private long id;
    private String title;
    private String seller;
    private double price;
    @SerializedName("old_price")
    private Double oldPrice; // nullable: null/absent ⇒ no discount
    private double rating;
    @SerializedName("review_count")
    private int reviewCount;
    @SerializedName("is_available")
    private boolean isAvailable;
    @SerializedName("is_featured")
    private boolean isFeatured;
    private List<ProductImageResponse> images;
    // only present in detail endpoint
    private String description;
    @SerializedName("category_id")
    private long categoryId;
    private List<ProductSizeResponse> sizes;
    private List<ProductColorResponse> colors;

    public long getId() { return id; }
    public String getTitle() { return title; }
    public String getSeller() { return seller != null ? seller : ""; }
    public double getPrice() { return price; }
    public Double getOldPrice() { return oldPrice; }
    public double getRating() { return rating; }
    public int getReviewCount() { return reviewCount; }
    public boolean isAvailable() { return isAvailable; }
    public boolean isFeatured() { return isFeatured; }
    public List<ProductImageResponse> getImages() { return images != null ? images : new ArrayList<>(); }
    public String getDescription() { return description; }
    public long getCategoryId() { return categoryId; }
    public List<ProductSizeResponse> getSizes() { return sizes != null ? sizes : new ArrayList<>(); }
    public List<ProductColorResponse> getColors() { return colors != null ? colors : new ArrayList<>(); }
}
