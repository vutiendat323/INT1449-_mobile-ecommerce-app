package com.example.app.Data.Remote.Model;

public class RemoveFromCartRequest {
    private long cartId;

    public RemoveFromCartRequest(long cartId) {
        this.cartId = cartId;
    }

    public long getCartId() {
        return cartId;
    }

    public void setCartId(long cartId) {
        this.cartId = cartId;
    }
}
