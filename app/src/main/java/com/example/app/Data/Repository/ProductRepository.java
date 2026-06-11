package com.example.app.Data.Repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.app.Domain.Model.Product;
import com.example.app.Data.Remote.Api.APIClient;
import com.example.app.Data.Remote.Api.ProductApi;
import com.example.app.Data.Remote.Model.ProductColorResponse;
import com.example.app.Data.Remote.Model.ProductImageResponse;
import com.example.app.Data.Remote.Model.ProductListItemResponse;
import com.example.app.Data.Remote.Model.ProductSizeResponse;
import com.example.app.Util.ApiErrorParser;
import com.example.app.Util.NetworkResult;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProductRepository {
    private final ProductApi productApi;
    private final MutableLiveData<NetworkResult<List<Product>>> specialProducts = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<Product>> productDetail = new MutableLiveData<>();

    public ProductRepository() {
        productApi = APIClient.getClient().create(ProductApi.class);
    }

    static Product toProduct(ProductListItemResponse r) {
        ArrayList<String> pics = new ArrayList<>();
        if (r.getImages() != null) {
            for (ProductImageResponse img : r.getImages()) pics.add(img.getUrl());
        }
        ArrayList<String> sizes = new ArrayList<>();
        if (r.getSizes() != null) {
            for (ProductSizeResponse s : r.getSizes()) sizes.add(s.getSize());
        }
        ArrayList<String> colors = new ArrayList<>();
        if (r.getColors() != null) {
            for (ProductColorResponse c : r.getColors()) colors.add(c.getHexColor());
        }
        Product p = new Product(r.getId(), r.getTitle(),
                r.getDescription() != null ? r.getDescription() : "",
                null, sizes, colors, pics,
                r.getPrice(), r.getOldPrice() != null ? r.getOldPrice() : 0.0,
                r.getReviewCount(), r.getRating(), 0);
        p.setSeller(r.getSeller());
        return p;
    }

    /** Fetches New Arrivals — newest available products (replaces old /featured call). */
    public void getSpecialProducts() {
        specialProducts.setValue(new NetworkResult.Loading<>());
        productApi.getNewArrivals(10).enqueue(new Callback<List<ProductListItemResponse>>() {
            @Override
            public void onResponse(Call<List<ProductListItemResponse>> call,
                                   Response<List<ProductListItemResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Product> result = new ArrayList<>();
                    for (ProductListItemResponse r : response.body()) result.add(toProduct(r));
                    specialProducts.postValue(new NetworkResult.Success<>(result));
                } else {
                    specialProducts.postValue(new NetworkResult.Error<>(
                            ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<List<ProductListItemResponse>> call, Throwable t) {
                specialProducts.postValue(new NetworkResult.Error<>(
                        ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public LiveData<NetworkResult<List<Product>>> getSpecialProductsData() {
        return specialProducts;
    }

    public void loadProductDetail(long id) {
        productDetail.setValue(new NetworkResult.Loading<>());
        productApi.getProductDetail(id).enqueue(new Callback<ProductListItemResponse>() {
            @Override
            public void onResponse(Call<ProductListItemResponse> call, Response<ProductListItemResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    productDetail.postValue(new NetworkResult.Success<>(toProduct(response.body())));
                } else {
                    productDetail.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<ProductListItemResponse> call, Throwable t) {
                productDetail.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public LiveData<NetworkResult<Product>> getProductDetailData() {
        return productDetail;
    }
}
