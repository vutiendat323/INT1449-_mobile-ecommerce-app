package com.example.app.Data.Remote.Api;

import com.example.app.Data.Remote.Model.AddToCartRequest;
import com.example.app.Data.Remote.Model.CartCountResponse;
import com.example.app.Data.Remote.Model.CartItemResponse;
import com.example.app.Data.Remote.Model.UpdateCartRequest;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface CartApi {
    @GET("cart")
    Call<List<CartItemResponse>> getCartItems();

    @GET("cart/count")
    Call<CartCountResponse> getCartItemCount();

    @POST("cart")
    Call<CartItemResponse> addToCart(@Body AddToCartRequest request);

    @PATCH("cart/{itemId}")
    Call<CartItemResponse> updateCartItem(@Path("itemId") long itemId, @Body UpdateCartRequest request);

    @DELETE("cart/{itemId}")
    Call<Void> removeCartItem(@Path("itemId") long itemId);

    @DELETE("cart")
    Call<Void> clearCart();
}
