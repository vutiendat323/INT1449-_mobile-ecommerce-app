package com.example.app.Data.Remote.Api;

import com.example.app.Data.Remote.Model.ProductListItemResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

import retrofit2.http.Query;

public interface ProductApi {
    /** New Arrivals — newest available products regardless of is_featured flag */
    @GET("products/new-arrivals")
    Call<List<ProductListItemResponse>> getNewArrivals(@Query("limit") int limit);

    /** Keep old endpoint for backward compat (featured products only) */
    @GET("products/featured")
    Call<List<ProductListItemResponse>> getFeaturedProducts();

    @GET("products/{id}")
    Call<ProductListItemResponse> getProductDetail(@Path("id") long id);
}
