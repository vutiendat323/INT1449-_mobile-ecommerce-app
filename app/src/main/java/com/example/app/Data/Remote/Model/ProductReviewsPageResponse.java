package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Map;

public class ProductReviewsPageResponse {
    @SerializedName("stats") private Stats stats;
    @SerializedName("items") private List<ReviewResponse> items;
    @SerializedName("page")  private int page;
    @SerializedName("limit") private int limit;

    public Stats getStats()                { return stats; }
    public List<ReviewResponse> getItems() { return items; }
    public int getPage()                   { return page; }
    public int getLimit()                  { return limit; }

    public static class Stats {
        @SerializedName("avg_rating")    private double avgRating;
        @SerializedName("total")         private int total;
        @SerializedName("distribution")  private Map<String, Integer> distribution;

        public double getAvgRating()                    { return avgRating; }
        public int getTotal()                           { return total; }
        public Map<String, Integer> getDistribution()   { return distribution; }

        public int getCount(int star) {
            if (distribution == null) return 0;
            Integer v = distribution.get(String.valueOf(star));
            return v != null ? v : 0;
        }
    }
}
