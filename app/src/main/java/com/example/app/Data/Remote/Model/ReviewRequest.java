package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;

public class ReviewRequest {
    @SerializedName("order_id")   private final long orderId;
    @SerializedName("product_id") private final long productId;
    @SerializedName("rating")     private final int rating;
    @SerializedName("comment")    private final String comment;

    public ReviewRequest(long orderId, long productId, int rating, String comment) {
        this.orderId   = orderId;
        this.productId = productId;
        this.rating    = rating;
        this.comment   = comment;
    }
}
