package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class OrderResponse {
    private long id;
    @SerializedName("order_number")   private String orderNumber;
    private String status;
    @SerializedName("payment_method") private String paymentMethod;
    @SerializedName("payment_status") private String paymentStatus;
    @SerializedName("total_price")    private double totalPrice;
    @SerializedName("shipping_address") private Map<String, Object> shippingAddress;
    @SerializedName("created_at")     private String createdAt;
    private List<OrderItemResponse> items;

    public long getId()               { return id; }
    public String getOrderNumber()    { return orderNumber; }
    public String getStatus()         { return status; }
    public String getPaymentMethod()  { return paymentMethod != null ? paymentMethod : "COD"; }
    public String getPaymentStatus()  { return paymentStatus != null ? paymentStatus : "Pending"; }
    public double getTotalPrice()     { return totalPrice; }
    public Map<String, Object> getShippingAddress() { return shippingAddress; }
    public String getCreatedAt()      { return createdAt; }
    public List<OrderItemResponse> getItems() { return items != null ? items : new ArrayList<>(); }
}
