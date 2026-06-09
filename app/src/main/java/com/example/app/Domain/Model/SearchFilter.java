package com.example.app.Domain.Model;

public class SearchFilter {
    public float minPrice;
    public float maxPrice;
    public String colorHex;
    public String location;

    public SearchFilter() {
        minPrice = 0f;
        maxPrice = 100000f;
        colorHex = "";
        location = "";
    }

    public SearchFilter(float minPrice, float maxPrice, String colorHex, String location) {
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
        this.colorHex = colorHex;
        this.location = location;
    }
}
