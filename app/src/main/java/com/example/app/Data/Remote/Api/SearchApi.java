package com.example.app.Data.Remote.Api;

import com.example.app.Data.Remote.Model.PopularSearchResponse;
import com.example.app.Data.Remote.Model.SearchResultResponse;
import com.example.app.Data.Remote.Model.SuggestionItemResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface SearchApi {
    @GET("products/popular-searches")
    Call<List<PopularSearchResponse>> getPopularSearches();

    @GET("products/search")
    Call<SearchResultResponse> search(
            @Query("q") String query,
            @Query("sort") String sort,
            @Query("min_price") Float minPrice,
            @Query("max_price") Float maxPrice,
            @Query("page") int page,
            @Query("limit") int limit
    );

    @GET("products/search-suggestions")
    Call<List<SuggestionItemResponse>> getSuggestions(@Query("q") String query, @Query("limit") int limit);
}
