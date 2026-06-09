package com.example.app.Data.Remote.Model;

import java.util.ArrayList;
import java.util.List;

public class SearchResultResponse {
    private List<ProductListItemResponse> items;
    private int total;
    private int page;
    private int limit;

    public List<ProductListItemResponse> getItems() { return items != null ? items : new ArrayList<>(); }
    public int getTotal() { return total; }
    public int getPage() { return page; }
    public int getLimit() { return limit; }
}
