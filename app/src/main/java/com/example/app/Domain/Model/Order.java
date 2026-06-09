package com.example.app.Domain.Model;

import android.os.Parcel;
import android.os.Parcelable;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class Order implements Parcelable {
    private String orderStatus;
    private float totalPrice;
    private List<Cart> products;
    private Address address;
    private String date;
    private long orderId;
    private float myRating;
    private String paymentMethod  = "COD";
    private String paymentStatus  = "Pending";

    public Order(String orderStatus, float totalPrice, List<Cart> products,
                 Address address, String date, long orderId) {
        this.orderStatus = orderStatus;
        this.totalPrice  = totalPrice;
        this.products    = products;
        this.address     = address;
        this.date        = date;
        this.orderId     = orderId;
        this.myRating    = 0f;
    }

    public Order(String orderStatus, float totalPrice, List<Cart> products, Address address) {
        this.orderStatus = orderStatus;
        this.totalPrice  = totalPrice;
        this.products    = products;
        this.address     = address;
        this.date = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
        this.orderId = System.currentTimeMillis();
    }

    protected Order(Parcel in) {
        orderStatus   = in.readString();
        totalPrice    = in.readFloat();
        address       = in.readParcelable(Address.class.getClassLoader());
        date          = in.readString();
        orderId       = in.readLong();
        products      = in.readArrayList(Cart.class.getClassLoader());
        myRating      = in.readFloat();
        paymentMethod = in.readString();
        paymentStatus = in.readString();
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(orderStatus);
        dest.writeFloat(totalPrice);
        dest.writeParcelable(address, flags);
        dest.writeString(date);
        dest.writeLong(orderId);
        dest.writeList(products);
        dest.writeFloat(myRating);
        dest.writeString(paymentMethod != null ? paymentMethod : "COD");
        dest.writeString(paymentStatus != null ? paymentStatus : "Pending");
    }

    @Override
    public int describeContents() { return 0; }

    public static final Creator<Order> CREATOR = new Creator<Order>() {
        @Override public Order createFromParcel(Parcel in) { return new Order(in); }
        @Override public Order[] newArray(int size) { return new Order[size]; }
    };

    public String getOrderStatus()   { return orderStatus; }
    public float  getTotalPrice()    { return totalPrice; }
    public List<Cart> getProducts()  { return products; }
    public Address getAddress()      { return address; }
    public String getDate()          { return date; }
    public long   getOrderId()       { return orderId; }
    public float  getMyRating()      { return myRating; }
    public String getPaymentMethod() { return paymentMethod != null ? paymentMethod : "COD"; }
    public String getPaymentStatus() { return paymentStatus != null ? paymentStatus : "Pending"; }

    public void setOrderStatus(String v)  { this.orderStatus = v; }
    public void setTotalPrice(float v)    { this.totalPrice = v; }
    public void setProducts(List<Cart> v) { this.products = v; }
    public void setAddress(Address v)     { this.address = v; }
    public void setDate(String v)         { this.date = v; }
    public void setOrderId(long v)        { this.orderId = v; }
    public void setMyRating(float v)      { this.myRating = v; }
    public void setPaymentMethod(String v){ this.paymentMethod = v; }
    public void setPaymentStatus(String v){ this.paymentStatus = v; }
}
