package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;

public class ReviewResponse {
    @SerializedName("id")         private long id;
    @SerializedName("user_id")    private long userId;
    @SerializedName("product_id") private Long productId;
    @SerializedName("order_id")   private Long orderId;
    @SerializedName("rating")     private int rating;
    @SerializedName("comment")    private String comment;
    @SerializedName("created_at") private String createdAt;
    @SerializedName("user_name")  private String userName;

    public long getId()          { return id; }
    public long getUserId()      { return userId; }
    public Long getProductId()   { return productId; }
    public Long getOrderId()     { return orderId; }
    public int getRating()       { return rating; }
    public String getComment()   { return comment; }
    public String getCreatedAt() { return createdAt; }
    public String getUserName()  { return userName; }
}
