package com.example.app.Data.Remote.Api;

import com.example.app.Data.Remote.Model.ProductListItemResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface FavoriteApi {
    @GET("favorites")
    Call<List<ProductListItemResponse>> getFavorites();

    @POST("favorites/{productId}")
    Call<Void> addFavorite(@Path("productId") long productId);

    @DELETE("favorites/{productId}")
    Call<Void> removeFavorite(@Path("productId") long productId);
}
