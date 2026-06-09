package com.example.app.Data.Remote.Api;

import com.example.app.Data.Remote.Model.CategoryResponse;
import com.example.app.Data.Remote.Model.ProductListItemResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface CategoryApi {
    @GET("categories")
    Call<List<CategoryResponse>> getCategories();

    @GET("categories/{id}/products")
    Call<List<ProductListItemResponse>> getProductByCategory(
            @Path("id") long id,
            @Query("sort") String sort
    );
}
