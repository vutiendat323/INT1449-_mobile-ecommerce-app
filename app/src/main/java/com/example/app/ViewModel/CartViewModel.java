package com.example.app.ViewModel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import com.example.app.Domain.Model.Cart;
import com.example.app.Data.Remote.Model.AddToCartRequest;
import com.example.app.Data.Repository.CartRepository;
import com.example.app.Util.NetworkResult;

import java.util.List;

public class CartViewModel extends ViewModel {
    private final CartRepository cartRepository;

    public LiveData<NetworkResult<List<Cart>>> cartItems;
    public LiveData<NetworkResult<Void>> cartActionStatus;
    public LiveData<NetworkResult<Integer>> count;

    public LiveData<NetworkResult<Integer>> getCount() {
        return count;
    }

    public CartViewModel() {
        cartRepository = new CartRepository();
        this.cartItems = cartRepository.getCartItemsLiveData();
        this.cartActionStatus = cartRepository.getCartActionStatusLiveData();
        this.count = cartRepository.getCount();
    }

    public void getCartItemCount() {
        cartRepository.getCartItemCount();
    }

    public void loadCartItems() {
        cartRepository.getCartItems();
    }

    public void incrementCartItemQuantity(long cartId, long currentQuantity) {
        cartRepository.updateCartItemQuantity(cartId, currentQuantity + 1);
    }

    public void decrementCartItemQuantity(long cartId, long currentQuantity) {
        cartRepository.updateCartItemQuantity(cartId, currentQuantity - 1);
    }

    public void removeCartItem(long cartId) {
        cartRepository.removeCartItem(cartId);
    }

    public void addToCart(AddToCartRequest request) {
        cartRepository.addToCart(request);
    }

    public LiveData<Double> getSubtotal() {
        return Transformations.map(cartItems, networkResult -> {
            if (networkResult instanceof NetworkResult.Success) {
                double sum = 0.0;
                List<Cart> carts = ((NetworkResult.Success<List<Cart>>) networkResult).getData();
                if (carts != null) {
                    for (Cart cart : carts) {
                        if (cart.getProduct() != null) {
                            sum += cart.getQuantity() * cart.getProduct().getPrice();
                        }
                    }
                }
                return sum;
            }
            return 0.0;
        });
    }

    public LiveData<Double> getDeliveryFee() {
        return Transformations.map(getSubtotal(), subtotal -> subtotal > 0 ? 5.0 : 0.0);
    }

    public LiveData<Double> getTotalTax() {
        return Transformations.map(getSubtotal(), subtotal -> subtotal * 0.10);
    }

    public LiveData<Double> getTotalAmount() {
        return Transformations.map(getSubtotal(), subtotal -> {
            double deliveryFee = subtotal > 0 ? 5.0 : 0.0;
            double totalTax = subtotal * 0.10;
            return subtotal + deliveryFee + totalTax;
        });
    }
}
