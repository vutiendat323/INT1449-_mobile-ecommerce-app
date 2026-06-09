package com.example.app.Data.Remote.Api;

import com.example.app.Data.Remote.Model.OrderResponse;
import com.example.app.Data.Remote.Model.PlaceOrderRequest;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface OrderApi {
    @POST("orders")
    Call<OrderResponse> placeOrder(@Body PlaceOrderRequest request);

    @GET("orders")
    Call<List<OrderResponse>> getUserOrders();

    @PATCH("orders/{orderId}/cancel")
    Call<OrderResponse> cancelOrder(@Path("orderId") long orderId);
}
