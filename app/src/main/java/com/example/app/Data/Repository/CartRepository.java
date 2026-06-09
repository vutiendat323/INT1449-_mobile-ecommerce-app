package com.example.app.Data.Repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.app.Domain.Model.Cart;
import com.example.app.Domain.Model.Product;
import com.example.app.Data.Remote.Api.APIClient;
import com.example.app.Data.Remote.Api.CartApi;
import com.example.app.Data.Remote.Model.AddToCartRequest;
import com.example.app.Data.Remote.Model.CartCountResponse;
import com.example.app.Data.Remote.Model.CartItemResponse;
import com.example.app.Data.Remote.Model.UpdateCartRequest;
import com.example.app.Util.ApiErrorParser;
import com.example.app.Util.NetworkResult;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CartRepository {
    private final CartApi cartApi;
    private final MutableLiveData<NetworkResult<List<Cart>>> cartItems = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<Void>> cartActionStatus = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<Integer>> countData = new MutableLiveData<>();

    public CartRepository() {
        cartApi = APIClient.getClient().create(CartApi.class);
    }

    private Cart toCart(CartItemResponse r) {
        Product product = r.getProduct() != null ? ProductRepository.toProduct(r.getProduct()) : new Product();
        return new Cart(r.getSize() != null ? r.getSize() : "",
                r.getColor() != null ? r.getColor() : "",
                r.getQuantity(), product, r.getId());
    }

    public void getCartItemCount() {
        countData.postValue(new NetworkResult.Loading<>());
        cartApi.getCartItemCount().enqueue(new Callback<CartCountResponse>() {
            @Override
            public void onResponse(Call<CartCountResponse> call, Response<CartCountResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    countData.postValue(new NetworkResult.Success<>(response.body().getCount()));
                } else {
                    countData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<CartCountResponse> call, Throwable t) {
                countData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public LiveData<NetworkResult<Integer>> getCount() {
        return countData;
    }

    public void addToCart(AddToCartRequest request) {
        cartActionStatus.postValue(new NetworkResult.Loading<>());
        cartApi.addToCart(request).enqueue(new Callback<CartItemResponse>() {
            @Override
            public void onResponse(Call<CartItemResponse> call, Response<CartItemResponse> response) {
                if (response.isSuccessful()) {
                    cartActionStatus.setValue(new NetworkResult.Success<>(null));
                    getCartItems();
                } else {
                    cartActionStatus.setValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<CartItemResponse> call, Throwable t) {
                cartActionStatus.setValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void getCartItems() {
        cartItems.postValue(new NetworkResult.Loading<>());
        cartApi.getCartItems().enqueue(new Callback<List<CartItemResponse>>() {
            @Override
            public void onResponse(Call<List<CartItemResponse>> call, Response<List<CartItemResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Cart> result = new ArrayList<>();
                    for (CartItemResponse r : response.body()) result.add(toCart(r));
                    cartItems.setValue(new NetworkResult.Success<>(result));
                } else {
                    cartItems.setValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<List<CartItemResponse>> call, Throwable t) {
                cartItems.setValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void updateCartItemQuantity(long itemId, long newQuantity) {
        cartActionStatus.postValue(new NetworkResult.Loading<>());
        UpdateCartRequest req = new UpdateCartRequest(newQuantity);
        cartApi.updateCartItem(itemId, req).enqueue(new Callback<CartItemResponse>() {
            @Override
            public void onResponse(Call<CartItemResponse> call, Response<CartItemResponse> response) {
                if (response.isSuccessful()) {
                    cartActionStatus.setValue(new NetworkResult.Success<>(null));
                    getCartItems();
                } else {
                    cartActionStatus.setValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<CartItemResponse> call, Throwable t) {
                cartActionStatus.setValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void removeCartItem(long itemId) {
        cartActionStatus.postValue(new NetworkResult.Loading<>());
        cartApi.removeCartItem(itemId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    cartActionStatus.setValue(new NetworkResult.Success<>(null));
                    getCartItems();
                } else {
                    cartActionStatus.setValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                cartActionStatus.setValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public LiveData<NetworkResult<List<Cart>>> getCartItemsLiveData() {
        return cartItems;
    }

    public LiveData<NetworkResult<Void>> getCartActionStatusLiveData() {
        return cartActionStatus;
    }

    public void clear() {
        cartItems.setValue(null);
        cartActionStatus.setValue(null);
    }
}
