package com.example.app.Domain.Model;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

import java.io.Serializable;
import java.util.Objects;

public class Address implements Parcelable, Serializable {
    private int id;
    private String addressTitle;
    private String fullName;
    private String street;
    private String phone;
    private String city;
    private String state;
    private String country;
    private String postcode;
    private boolean isDefault;

    public Address(int id, String addressTitle, String fullName, String street, String phone,
                   String city, String state, String country, String postcode) {
        this.id = id;
        this.addressTitle = addressTitle;
        this.fullName = fullName;
        this.street = street;
        this.phone = phone;
        this.city = city;
        this.state = state;
        this.country = country;
        this.postcode = postcode;
        this.isDefault = false;
    }

    // Legacy 7-arg constructor — country/postcode default to "".
    public Address(int id, String addressTitle, String fullName, String street, String phone,
                   String city, String state) {
        this(id, addressTitle, fullName, street, phone, city, state, "", "");
    }

    // Legacy 6-arg constructor — id=0, country/postcode default to "".
    public Address(String addressTitle, String fullName, String street, String phone,
                   String city, String state) {
        this(0, addressTitle, fullName, street, phone, city, state, "", "");
    }

    // 5-field convenience constructor for the Shipping Address form.
    public Address(String street, String city, String postcode, String phone, String country) {
        this(0, "", "", street, phone, city, "", country, postcode);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getAddressTitle() { return addressTitle; }
    public void setAddressTitle(String addressTitle) { this.addressTitle = addressTitle; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getStreet() { return street; }
    public void setStreet(String street) { this.street = street; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getPostcode() { return postcode; }
    public void setPostcode(String postcode) { this.postcode = postcode; }

    public boolean isDefault() { return isDefault; }
    public void setDefault(boolean isDefault) { this.isDefault = isDefault; }

    // ── Parcelable: read/write order must match ──
    protected Address(Parcel in) {
        id = in.readInt();
        addressTitle = in.readString();
        fullName = in.readString();
        street = in.readString();
        phone = in.readString();
        city = in.readString();
        state = in.readString();
        country = in.readString();
        postcode = in.readString();
        isDefault = in.readByte() != 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        dest.writeInt(id);
        dest.writeString(addressTitle);
        dest.writeString(fullName);
        dest.writeString(street);
        dest.writeString(phone);
        dest.writeString(city);
        dest.writeString(state);
        dest.writeString(country);
        dest.writeString(postcode);
        dest.writeByte((byte) (isDefault ? 1 : 0));
    }

    public static final Creator<Address> CREATOR = new Creator<Address>() {
        @Override public Address createFromParcel(Parcel in) { return new Address(in); }
        @Override public Address[] newArray(int size) { return new Address[size]; }
    };

    @Override
    public int describeContents() { return 0; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Address a = (Address) o;
        return id == a.id &&
                Objects.equals(addressTitle, a.addressTitle) &&
                Objects.equals(fullName, a.fullName) &&
                Objects.equals(street, a.street) &&
                Objects.equals(phone, a.phone) &&
                Objects.equals(city, a.city) &&
                Objects.equals(state, a.state) &&
                Objects.equals(country, a.country) &&
                Objects.equals(postcode, a.postcode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, addressTitle, fullName, street, phone, city, state, country, postcode);
    }
}
