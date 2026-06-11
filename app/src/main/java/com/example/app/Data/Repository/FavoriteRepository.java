package com.example.app.Data.Repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.app.Data.Remote.Api.APIClient;
import com.example.app.Data.Remote.Api.FavoriteApi;
import com.example.app.Data.Remote.Model.ProductListItemResponse;
import com.example.app.Domain.Model.Product;
import com.example.app.Util.ApiErrorParser;
import com.example.app.Util.NetworkResult;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FavoriteRepository {
    private final FavoriteApi api;
    private final MutableLiveData<NetworkResult<List<Product>>> products = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<Void>> actionStatus = new MutableLiveData<>();

    public FavoriteRepository() {
        api = APIClient.getClient().create(FavoriteApi.class);
    }

    public void loadFavorites() {
        products.setValue(new NetworkResult.Loading<>());
        // Generous page so the saved list isn't capped at the default 20 (backend caps 100).
        api.getFavorites(1, 100).enqueue(new Callback<List<ProductListItemResponse>>() {
            @Override
            public void onResponse(Call<List<ProductListItemResponse>> call, Response<List<ProductListItemResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Product> result = new ArrayList<>();
                    for (ProductListItemResponse r : response.body()) result.add(ProductRepository.toProduct(r));
                    products.postValue(new NetworkResult.Success<>(result));
                } else {
                    products.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<List<ProductListItemResponse>> call, Throwable t) {
                products.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void addFavorite(long productId) {
        api.addFavorite(productId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    actionStatus.postValue(new NetworkResult.Success<>(null));
                } else {
                    actionStatus.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                actionStatus.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void removeFavorite(long productId) {
        api.removeFavorite(productId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    actionStatus.postValue(new NetworkResult.Success<>(null));
                } else {
                    actionStatus.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                actionStatus.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public LiveData<NetworkResult<List<Product>>> getProducts() { return products; }
    public LiveData<NetworkResult<Void>> getActionStatus() { return actionStatus; }
}
