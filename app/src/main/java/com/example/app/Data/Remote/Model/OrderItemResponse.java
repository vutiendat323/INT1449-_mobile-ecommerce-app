package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;

public class OrderItemResponse {
    private long id;
    @SerializedName("product_id")
    private Long productId;
    private String size;
    private String color;
    private long quantity;
    @SerializedName("unit_price")
    private double unitPrice;
    private ProductListItemResponse product;
    @SerializedName("my_rating")
    private Float myRating;

    public long getId() { return id; }
    public Long getProductId() { return productId; }
    public String getSize() { return size != null ? size : ""; }
    public String getColor() { return color != null ? color : ""; }
    public long getQuantity() { return quantity; }
    public double getUnitPrice() { return unitPrice; }
    public ProductListItemResponse getProduct() { return product; }
    public Float getMyRating() { return myRating; }
}
