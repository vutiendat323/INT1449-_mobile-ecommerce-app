package com.example.app.Data.Remote.Model;

import com.example.app.Domain.Model.Cart;
import java.util.List;

public class CartResponse {
    private List<Cart> cartItems;

    public CartResponse(List<Cart> cartItems) {
        this.cartItems = cartItems;
    }

    public List<Cart> getCartItems() {
        return cartItems;
    }

    public void setCartItems(List<Cart> cartItems) {
        this.cartItems = cartItems;
    }
}