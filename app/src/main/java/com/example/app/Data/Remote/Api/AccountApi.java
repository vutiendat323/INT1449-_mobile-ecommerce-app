package com.example.app.Data.Remote.Api;

import com.example.app.Data.Remote.Model.AddressResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

public interface AccountApi {
    @POST("addresses")
    Call<AddressResponse> addAddress(@Body AddressResponse address);

    @GET("addresses")
    Call<List<AddressResponse>> getUserAddresses();

    @DELETE("addresses/{id}")
    Call<Void> deleteAddress(@Path("id") int id);

    @PUT("addresses/{id}")
    Call<AddressResponse> updateAddress(@Path("id") int id, @Body AddressResponse address);

    @PATCH("addresses/{id}/default")
    Call<AddressResponse> setDefaultAddress(@Path("id") int id);
}
