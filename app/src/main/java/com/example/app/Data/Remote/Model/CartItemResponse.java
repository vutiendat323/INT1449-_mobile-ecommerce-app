package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;

public class CartItemResponse {
    private long id;
    @SerializedName("product_id")
    private long productId;
    private String size;
    private String color;
    private long quantity;
    private ProductListItemResponse product;

    public long getId() { return id; }
    public long getProductId() { return productId; }
    public String getSize() { return size; }
    public String getColor() { return color; }
    public long getQuantity() { return quantity; }
    public ProductListItemResponse getProduct() { return product; }
}
