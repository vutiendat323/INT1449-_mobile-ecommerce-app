package com.example.app.Data.Repository;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.app.Domain.Model.Category;
import com.example.app.Domain.Model.Product;
import com.example.app.Data.Remote.Api.APIClient;
import com.example.app.Data.Remote.Api.CategoryApi;
import com.example.app.Data.Remote.Model.CategoryResponse;
import com.example.app.Data.Remote.Model.ProductListItemResponse;
import com.example.app.Util.ApiErrorParser;
import com.example.app.Util.NetworkResult;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CategoryRepository {
    private final CategoryApi categoryApi;
    private final MutableLiveData<NetworkResult<List<Product>>> productData = new MutableLiveData<>();

    public CategoryRepository() {
        categoryApi = APIClient.getClient().create(CategoryApi.class);
    }

    public LiveData<ArrayList<Category>> getCategory() {
        MutableLiveData<ArrayList<Category>> categoriesData = new MutableLiveData<>();
        categoryApi.getCategories().enqueue(new Callback<List<CategoryResponse>>() {
            @Override
            public void onResponse(Call<List<CategoryResponse>> call, Response<List<CategoryResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ArrayList<Category> result = new ArrayList<>();
                    for (CategoryResponse r : response.body()) {
                        result.add(new Category(r.getId(), r.getName(),
                                r.getImageUrl() != null ? r.getImageUrl() : "",
                                r.getProductCount()));
                    }
                    categoriesData.setValue(result);
                }
            }

            @Override
            public void onFailure(Call<List<CategoryResponse>> call, Throwable t) {
                Log.e("RetrofitError", "Fetch Category failed: " + ApiErrorParser.fromThrowable(t));
            }
        });
        return categoriesData;
    }

    public void getProductsByCategory(long id) {
        getProductsByCategory(id, "newest");
    }

    public void getProductsByCategory(long id, String sort) {
        productData.setValue(new NetworkResult.Loading<>());
        categoryApi.getProductByCategory(id, sort).enqueue(new Callback<List<ProductListItemResponse>>() {
            @Override
            public void onResponse(Call<List<ProductListItemResponse>> call, Response<List<ProductListItemResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Product> result = new ArrayList<>();
                    for (ProductListItemResponse r : response.body()) result.add(ProductRepository.toProduct(r));
                    productData.postValue(new NetworkResult.Success<>(result));
                } else {
                    productData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<List<ProductListItemResponse>> call, Throwable t) {
                productData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public LiveData<NetworkResult<List<Product>>> getProductsData() {
        return productData;
    }
}
