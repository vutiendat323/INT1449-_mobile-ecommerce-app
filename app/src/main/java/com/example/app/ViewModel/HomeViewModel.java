package com.example.app.ViewModel;


import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.app.Domain.Model.Banner;
import com.example.app.Domain.Model.Category;
import com.example.app.Domain.Model.Product;
import com.example.app.Data.Repository.CategoryRepository;
import com.example.app.Data.Repository.HomeRepository;
import com.example.app.Data.Repository.ProductRepository;
import com.example.app.Util.NetworkResult;

import java.util.ArrayList;
import java.util.List;

public class HomeViewModel extends ViewModel {
    private final HomeRepository repository = new HomeRepository();
    private final LiveData<NetworkResult<List<Product>>> specialProducts;

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;


    public HomeViewModel() {
        this.productRepository = new ProductRepository();
        this.categoryRepository = new CategoryRepository();
        this.specialProducts = productRepository.getSpecialProductsData();

        getSpecialProducts();
    }

    public LiveData<ArrayList<Banner>> loadBanner() {
        return repository.loadBanner();
    }

    public void getSpecialProducts() {
        productRepository.getSpecialProducts();
    }

    public LiveData<NetworkResult<List<Product>>> getSpecialProductsData() {
        return specialProducts;
    }

    public LiveData<ArrayList<Category>> getCategory() {
        return categoryRepository.getCategory();
    }

    /** Trigger a full data reload — called from pull-to-refresh. */
    public void reloadAll() {
        productRepository.getSpecialProducts();
        categoryRepository.getCategory();
    }

}
