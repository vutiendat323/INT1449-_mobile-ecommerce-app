package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;
import java.util.Map;

public class PlaceOrderRequest {
    @SerializedName("address_id")
    private Integer addressId;
    @SerializedName("shipping_address")
    private Map<String, Object> shippingAddress;
    @SerializedName("payment_method")
    private String paymentMethod;

    public PlaceOrderRequest(int addressId, String paymentMethod) {
        this.addressId = addressId;
        this.paymentMethod = paymentMethod;
    }

    public PlaceOrderRequest(Map<String, Object> shippingAddress, String paymentMethod) {
        this.shippingAddress = shippingAddress;
        this.paymentMethod = paymentMethod;
    }

    // Backward-compat: default to COD
    public PlaceOrderRequest(int addressId) {
        this(addressId, "COD");
    }

    public PlaceOrderRequest(Map<String, Object> shippingAddress) {
        this(shippingAddress, "COD");
    }

    public Integer getAddressId()              { return addressId; }
    public Map<String, Object> getShippingAddress() { return shippingAddress; }
    public String getPaymentMethod()           { return paymentMethod; }
}
