package com.example.app.Data.Remote.Api;

import com.example.app.Data.Remote.Model.ProductReviewsPageResponse;
import com.example.app.Data.Remote.Model.ReviewRequest;
import com.example.app.Data.Remote.Model.ReviewResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ReviewApi {
    @POST("reviews")
    Call<ReviewResponse> submitReview(@Body ReviewRequest request);

    @GET("products/{product_id}/reviews")
    Call<ProductReviewsPageResponse> getProductReviews(
            @Path("product_id") long productId,
            @Query("page") int page,
            @Query("limit") int limit,
            @Query("sort") String sort
    );
}
