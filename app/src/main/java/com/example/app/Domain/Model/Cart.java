package com.example.app.Domain.Model;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

import java.io.Serializable;

public class Cart implements Parcelable, Serializable {
    private String size;
    private String color;
    private long quantity;
    private Product product;
    private long id;

    public Cart(String size, String color, long quantity, Product product, long id) {
        this.size = size;
        this.color = color;
        this.quantity = quantity;
        this.product = product;
        this.id = id;
    }

    public Cart(long quantity, Product product) {
        this.quantity = quantity;
        this.product = product;
    }

    protected Cart(Parcel in) {
        size = in.readString();
        color = in.readString();
        quantity = in.readLong();
        product = in.readParcelable(Product.class.getClassLoader());
        id = in.readLong();
    }

    public static final Creator<Cart> CREATOR = new Creator<Cart>() {
        @Override
        public Cart createFromParcel(Parcel in) {
            return new Cart(in);
        }

        @Override
        public Cart[] newArray(int size) {
            return new Cart[size];
        }
    };

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public long getQuantity() {
        return quantity;
    }

    public void setQuantity(long quantity) {
        this.quantity = quantity;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Cart cart = (Cart) o;
        return quantity == cart.quantity && id == cart.id &&
               java.util.Objects.equals(size, cart.size) &&
               java.util.Objects.equals(color, cart.color) &&
               java.util.Objects.equals(product, cart.product);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(size, color, quantity, product, id);
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        dest.writeString(size);
        dest.writeString(color);
        dest.writeLong(quantity);
        dest.writeParcelable(product, flags);
        dest.writeLong(id);
    }
}
