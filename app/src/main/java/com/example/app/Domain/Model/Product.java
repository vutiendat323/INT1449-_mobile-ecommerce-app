package com.example.app.Domain.Model;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

import java.io.Serializable;
import java.util.ArrayList;

public class Product implements Parcelable ,Serializable{
    private long id;
    private String title;
    private String description;
    private String offPercent;
    private ArrayList<String> size = new ArrayList<>();
    private ArrayList<String> color = new ArrayList<>();
    private ArrayList<String> picUrl = new ArrayList<>();
    private double price;
    private double oldPrice;
    private int review;
    private double rating;
    private int NumberInCart;
    private String seller = "";

    public Product(long id, String title, String description, String offPercent, ArrayList<String> size, ArrayList<String> color, ArrayList<String> picUrl, double price, double oldPrice, int review, double rating, int numberInCart) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.offPercent = offPercent;
        this.size   = size   != null ? size   : new ArrayList<>();
        this.color  = color  != null ? color  : new ArrayList<>();
        this.picUrl = picUrl != null ? picUrl : new ArrayList<>();
        this.price = price;
        this.oldPrice = oldPrice;
        this.review = review;
        this.rating = rating;
        NumberInCart = numberInCart;
        this.seller = "";
    }

    public Product() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getOffPercent() {
        return offPercent;
    }

    public void setOffPercent(String offPercent) {
        this.offPercent = offPercent;
    }

    @NonNull
    public ArrayList<String> getSize() {
        if (size == null) size = new ArrayList<>();
        return size;
    }

    public void setSize(ArrayList<String> size) {
        this.size = size != null ? size : new ArrayList<>();
    }

    @NonNull
    public ArrayList<String> getColor() {
        if (color == null) color = new ArrayList<>();
        return color;
    }

    public void setColor(ArrayList<String> color) {
        this.color = color != null ? color : new ArrayList<>();
    }

    @NonNull
    public ArrayList<String> getPicUrl() {
        if (picUrl == null) picUrl = new ArrayList<>();
        return picUrl;
    }

    public void setPicUrl(ArrayList<String> picUrl) {
        this.picUrl = picUrl != null ? picUrl : new ArrayList<>();
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public double getOldPrice() {
        return oldPrice;
    }

    public void setOldPrice(double oldPrice) {
        this.oldPrice = oldPrice;
    }

    public int getReview() {
        return review;
    }

    public void setReview(int review) {
        this.review = review;
    }

    public double getRating() {
        return rating;
    }

    public void setRating(double rating) {
        this.rating = rating;
    }

    public String getSeller() { return seller != null ? seller : ""; }
    public void setSeller(String seller) { this.seller = seller; }

    public int getNumberInCart() {
        return NumberInCart;
    }

    public void setNumberInCart(int numberInCart) {
        NumberInCart = numberInCart;
    }

    protected Product(Parcel in) {
        id = in.readLong();
        title = in.readString();
        description = in.readString();
        offPercent = in.readString();
        ArrayList<String> readSize  = in.createStringArrayList();
        ArrayList<String> readColor = in.createStringArrayList();
        ArrayList<String> readPics  = in.createStringArrayList();
        size   = readSize  != null ? readSize  : new ArrayList<>();
        color  = readColor != null ? readColor : new ArrayList<>();
        picUrl = readPics  != null ? readPics  : new ArrayList<>();
        price = in.readDouble();
        oldPrice = in.readDouble();
        review = in.readInt();
        rating = in.readDouble();
        NumberInCart = in.readInt();
        String readSeller = in.readString();
        seller = readSeller != null ? readSeller : "";
    }

    public static final Creator<Product> CREATOR = new Creator<Product>() {
        @Override
        public Product createFromParcel(Parcel in) {
            return new Product(in);
        }

        @Override
        public Product[] newArray(int size) {
            return new Product[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        dest.writeLong(id);
        dest.writeString(title);
        dest.writeString(description);
        dest.writeString(offPercent);
        dest.writeStringList(size);
        dest.writeStringList(color);
        dest.writeStringList(picUrl);
        dest.writeDouble(price);
        dest.writeDouble(oldPrice);
        dest.writeInt(review);
        dest.writeDouble(rating);
        dest.writeInt(NumberInCart);
        dest.writeString(seller != null ? seller : "");
    }
}
