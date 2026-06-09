package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;

public class AddressResponse {
    private int id;
    @SerializedName("address_title")
    private String addressTitle;
    @SerializedName("full_name")
    private String fullName;
    private String street;
    private String city;
    private String country;
    private String phone;
    private String postcode;
    @SerializedName("is_default")
    private boolean isDefault;

    public AddressResponse() {}

    public AddressResponse(String addressTitle, String fullName, String street,
                           String city, String country, String phone, String postcode, boolean isDefault) {
        this.addressTitle = addressTitle;
        this.fullName = fullName;
        this.street = street;
        this.city = city;
        this.country = country;
        this.phone = phone;
        this.postcode = postcode;
        this.isDefault = isDefault;
    }

    public int getId() { return id; }
    public String getAddressTitle() { return addressTitle != null ? addressTitle : ""; }
    public String getFullName() { return fullName != null ? fullName : ""; }
    public String getStreet() { return street != null ? street : ""; }
    public String getCity() { return city != null ? city : ""; }
    public String getCountry() { return country != null ? country : ""; }
    public String getPhone() { return phone != null ? phone : ""; }
    public String getPostcode() { return postcode != null ? postcode : ""; }
    public boolean isDefault() { return isDefault; }
}
