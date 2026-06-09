package com.example.app.Data.Remote.Model;

public class UpdateCartQuantityRequest {
    private long cartId;
    private long quantity;

    public UpdateCartQuantityRequest(long cartId, long quantity) {
        this.cartId = cartId;
        this.quantity = quantity;
    }

    public long getCartId() {
        return cartId;
    }

    public void setCartId(long cartId) {
        this.cartId = cartId;
    }

    public long getQuantity() {
        return quantity;
    }

    public void setQuantity(long quantity) {
        this.quantity = quantity;
    }
}
