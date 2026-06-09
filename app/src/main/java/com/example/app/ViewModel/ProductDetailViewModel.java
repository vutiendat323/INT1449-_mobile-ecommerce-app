package com.example.app.ViewModel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.app.Data.Remote.Model.AddToCartRequest;
import com.example.app.Data.Repository.CartRepository;
import com.example.app.Data.Repository.ProductRepository;
import com.example.app.Domain.Model.Product;
import com.example.app.Util.NetworkResult;

public class ProductDetailViewModel extends ViewModel {
    private final LiveData<NetworkResult<Void>> addToCartStatus;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;

    public ProductDetailViewModel() {
        this.cartRepository = new CartRepository();
        this.addToCartStatus = cartRepository.getCartActionStatusLiveData();
        this.productRepository = new ProductRepository();
    }

    public void addToCart(long productId, int quantity, String color, String size) {
        AddToCartRequest request = new AddToCartRequest(productId, quantity, size, color);
        cartRepository.addToCart(request);
    }

    public LiveData<NetworkResult<Void>> getAddToCartStatus() {
        return addToCartStatus;
    }

    public void loadProductDetail(long id) {
        productRepository.loadProductDetail(id);
    }

    public LiveData<NetworkResult<Product>> getProductDetailData() {
        return productRepository.getProductDetailData();
    }
}
