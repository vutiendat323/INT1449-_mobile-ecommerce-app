package com.example.app.Domain.Model;

public class PopularSearchItem {
    private final String name;
    private final String searchCount;
    private final String badge;
    private final String imageUrl;

    public PopularSearchItem(String name, String searchCount, String badge, String imageUrl) {
        this.name = name;
        this.searchCount = searchCount;
        this.badge = badge;
        this.imageUrl = imageUrl;
    }

    public String getName()        { return name; }
    public String getSearchCount() { return searchCount; }
    public String getBadge()       { return badge; }
    public String getImageUrl()    { return imageUrl; }
}
