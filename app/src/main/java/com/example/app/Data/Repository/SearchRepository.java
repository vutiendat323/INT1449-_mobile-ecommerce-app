package com.example.app.Data.Repository;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.app.Data.Remote.Api.APIClient;
import com.example.app.Data.Remote.Api.SearchApi;
import com.example.app.Data.Remote.Model.PopularSearchResponse;
import com.example.app.Data.Remote.Model.ProductListItemResponse;
import com.example.app.Data.Remote.Model.SearchResultResponse;
import com.example.app.Data.Remote.Model.SuggestionItemResponse;
import com.example.app.Domain.Model.PopularSearchItem;
import com.example.app.Domain.Model.Product;
import com.example.app.Util.ApiErrorParser;
import com.example.app.Util.NetworkResult;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SearchRepository {
    private static final String PREFS_NAME = "search_history";
    private static final String KEY_HISTORY = "history";
    // Single-page result size (backend caps at 100). Avoids truncating at the
    // default 20 while the results grid lives inside a NestedScrollView.
    private static final int SEARCH_PAGE_SIZE = 100;

    private final SearchApi api;
    private final Context context;
    private final MutableLiveData<NetworkResult<List<Product>>> results = new MutableLiveData<>();
    private final MutableLiveData<List<PopularSearchItem>> popularSearches = new MutableLiveData<>();
    private final MutableLiveData<List<SuggestionItemResponse>> suggestions = new MutableLiveData<>();
    private retrofit2.Call<List<SuggestionItemResponse>> pendingSuggestionCall;

    public SearchRepository(Context context) {
        this.context = context.getApplicationContext();
        this.api = APIClient.getClient().create(SearchApi.class);
    }

    private String mapSort(String clientSort) {
        if (clientSort == null) return "newest";
        switch (clientSort) {
            case "latest": return "newest";
            case "popular": return "rating";
            case "expensive": return "expensive";
            case "cheapest": return "cheapest";
            default: return "newest";
        }
    }

    public void search(String query, String sort, float minPrice, float maxPrice) {
        results.setValue(new NetworkResult.Loading<>());
        Float min = minPrice > 0 ? minPrice : null;
        Float max = maxPrice < 99999 ? maxPrice : null;
        // Request a generous page so results aren't silently truncated at the
        // default 20 (backend caps limit at 100). page=1.
        api.search(query, mapSort(sort), min, max, 1, SEARCH_PAGE_SIZE).enqueue(new Callback<SearchResultResponse>() {
            @Override
            public void onResponse(Call<SearchResultResponse> call, Response<SearchResultResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Product> result = new ArrayList<>();
                    for (ProductListItemResponse r : response.body().getItems()) {
                        result.add(ProductRepository.toProduct(r));
                    }
                    results.postValue(new NetworkResult.Success<>(result));
                } else {
                    results.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<SearchResultResponse> call, Throwable t) {
                results.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public LiveData<NetworkResult<List<Product>>> getResults() {
        return results;
    }

    public void loadPopularSearches() {
        api.getPopularSearches().enqueue(new Callback<List<PopularSearchResponse>>() {
            @Override
            public void onResponse(Call<List<PopularSearchResponse>> call, Response<List<PopularSearchResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<PopularSearchItem> items = new ArrayList<>();
                    for (PopularSearchResponse r : response.body()) {
                        items.add(new PopularSearchItem(r.getKeyword(), r.getCount(), r.getBadge(), r.getImageUrl()));
                    }
                    popularSearches.postValue(items);
                }
            }

            @Override
            public void onFailure(Call<List<PopularSearchResponse>> call, Throwable t) {
                popularSearches.postValue(new ArrayList<>());
            }
        });
    }

    public LiveData<List<PopularSearchItem>> getPopularSearches() {
        return popularSearches;
    }

    public void fetchSuggestions(String query) {
        if (pendingSuggestionCall != null) pendingSuggestionCall.cancel();
        if (query == null || query.trim().isEmpty()) {
            suggestions.setValue(new ArrayList<>());
            return;
        }
        pendingSuggestionCall = api.getSuggestions(query.trim(), 6);
        pendingSuggestionCall.enqueue(new Callback<List<SuggestionItemResponse>>() {
            @Override
            public void onResponse(Call<List<SuggestionItemResponse>> call,
                                   Response<List<SuggestionItemResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    suggestions.postValue(response.body());
                }
            }
            @Override
            public void onFailure(Call<List<SuggestionItemResponse>> call, Throwable t) {
                if (!call.isCanceled()) suggestions.postValue(new ArrayList<>());
            }
        });
    }

    public void clearSuggestions() {
        if (pendingSuggestionCall != null) pendingSuggestionCall.cancel();
        suggestions.setValue(new ArrayList<>());
    }

    public LiveData<List<SuggestionItemResponse>> getSuggestions() {
        return suggestions;
    }

    public List<String> loadHistory() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String json = prefs.getString(KEY_HISTORY, "");
        if (json.isEmpty()) return new ArrayList<>();
        Type type = new TypeToken<List<String>>() {}.getType();
        return new Gson().fromJson(json, type);
    }

    public void saveHistory(List<String> history) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_HISTORY, new Gson().toJson(history))
                .apply();
    }
}
