package com.example.app.Domain.Model;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

import java.io.Serializable;

public class Category implements Parcelable, Serializable {
    private long id;
    private String title;
    private String image;
    private int productCount;


    public Category(long id, String title, String image) {
        this(id, title, image, 0);
    }

    public Category(long id, String title, String image, int productCount) {
        this.id = id;
        this.title = title;
        this.image = image;
        this.productCount = productCount;
    }

    protected Category(Parcel in) {
        id = in.readLong();
        title = in.readString();
        image = in.readString();
        productCount = in.readInt();
    }

    public static final Creator<Category> CREATOR = new Creator<Category>() {
        @Override
        public Category createFromParcel(Parcel in) {
            return new Category(in);
        }

        @Override
        public Category[] newArray(int size) {
            return new Category[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    public int getProductCount() {
        return productCount;
    }

    public void setProductCount(int productCount) {
        this.productCount = productCount;
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        dest.writeLong(id);
        dest.writeString(title);
        dest.writeString(image);
        dest.writeInt(productCount);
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

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }
}
