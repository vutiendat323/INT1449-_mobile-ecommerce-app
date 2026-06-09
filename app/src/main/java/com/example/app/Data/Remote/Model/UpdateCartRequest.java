package com.example.app.Data.Remote.Model;

public class UpdateCartRequest {
    private long quantity;

    public UpdateCartRequest(long quantity) {
        this.quantity = quantity;
    }

    public long getQuantity() {
        return quantity;
    }

    public void setQuantity(long quantity) {
        this.quantity = quantity;
    }
}
