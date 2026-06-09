package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;

public class ProductColorResponse {
    private int id;
    @SerializedName("hex_color")
    private String hexColor;

    public int getId() { return id; }
    public String getHexColor() { return hexColor; }
}
