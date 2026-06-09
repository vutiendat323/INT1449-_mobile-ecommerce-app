package com.example.app.ViewModel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.app.Domain.Model.Product;
import com.example.app.Data.Repository.CategoryRepository;
import com.example.app.Util.NetworkResult;

import java.util.List;

public class ListItemViewModel extends ViewModel {
    private final CategoryRepository categoryRepository;
    private final LiveData<NetworkResult<List<Product>>> productData;

    public ListItemViewModel() {
        this.categoryRepository = new CategoryRepository();
        this.productData = categoryRepository.getProductsData();
    }

    public void getProductsByCategory(long id) {
        categoryRepository.getProductsByCategory(id, "newest");
    }

    public void getProductsByCategory(long id, String sort) {
        categoryRepository.getProductsByCategory(id, sort);
    }

    public LiveData<NetworkResult<List<Product>>> getProductsData() {
        return productData;
    }
}
