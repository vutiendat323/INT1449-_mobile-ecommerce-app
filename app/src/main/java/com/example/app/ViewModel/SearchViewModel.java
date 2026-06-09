package com.example.app.ViewModel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.app.Data.Remote.Model.SuggestionItemResponse;
import com.example.app.Data.Repository.SearchRepository;
import com.example.app.Domain.Model.PopularSearchItem;
import com.example.app.Domain.Model.Product;
import com.example.app.Domain.Model.SearchFilter;
import com.example.app.Util.NetworkResult;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

public class SearchViewModel extends AndroidViewModel {

    public enum SearchState { INITIAL, RESULTS }

    private final SearchRepository repository;
    private final MutableLiveData<SearchState> uiState = new MutableLiveData<>(SearchState.INITIAL);
    private final MutableLiveData<List<String>> history = new MutableLiveData<>(new ArrayList<>());

    private String lastQuery = "";
    private String activeTab  = "all";
    private SearchFilter activeFilter = new SearchFilter();
    // Browse mode = listing products with no keyword (e.g. "See All" New Arrivals).
    private boolean browseMode = false;

    public SearchViewModel(@NonNull Application application) {
        super(application);
        repository = new SearchRepository(application);
        // Load history off the main thread to avoid blocking SharedPreferences + Gson parse
        Executors.newSingleThreadExecutor().execute(() -> {
            List<String> saved = repository.loadHistory();
            history.postValue(saved);
        });
        repository.loadPopularSearches();
    }

    public void performSearch(String query) {
        query = query.trim();
        if (query.isEmpty()) return;
        browseMode = false;
        lastQuery = query;
        addToHistory(query);
        uiState.setValue(SearchState.RESULTS);
        repository.search(lastQuery, activeTab, activeFilter.minPrice, activeFilter.maxPrice);
    }

    /** Browse all products with no keyword, sorted by the given tab (e.g. "latest"). */
    public void browseAll(String tab) {
        browseMode = true;
        lastQuery = "";
        activeTab = tab;
        uiState.setValue(SearchState.RESULTS);
        repository.search("", tab, activeFilter.minPrice, activeFilter.maxPrice);
    }

    public void onQueryCleared() {
        browseMode = false;
        uiState.setValue(SearchState.INITIAL);
        repository.clearSuggestions();
    }

    public void fetchSuggestions(String query) {
        repository.fetchSuggestions(query);
    }

    public void clearSuggestions() {
        repository.clearSuggestions();
    }

    public LiveData<List<SuggestionItemResponse>> getSuggestions() {
        return repository.getSuggestions();
    }

    public void changeTab(String tab) {
        activeTab = tab;
        if (!lastQuery.isEmpty() || browseMode) {
            repository.search(lastQuery, tab, activeFilter.minPrice, activeFilter.maxPrice);
        }
    }

    public void applyFilter(SearchFilter filter) {
        activeFilter = filter;
        if (!lastQuery.isEmpty() || browseMode) {
            repository.search(lastQuery, activeTab, filter.minPrice, filter.maxPrice);
        }
    }

    public void removeHistoryItem(String term) {
        List<String> current = new ArrayList<>(safeHistory());
        current.remove(term);
        history.setValue(current);
        repository.saveHistory(current);
    }

    public void clearHistory() {
        history.setValue(new ArrayList<>());
        repository.saveHistory(new ArrayList<>());
    }

    private void addToHistory(String query) {
        List<String> current = new ArrayList<>(safeHistory());
        current.remove(query);
        current.add(0, query);
        if (current.size() > 8) current = current.subList(0, 8);
        List<String> trimmed = new ArrayList<>(current);
        history.setValue(trimmed);
        repository.saveHistory(trimmed);
    }

    private List<String> safeHistory() {
        List<String> h = history.getValue();
        return h != null ? h : new ArrayList<>();
    }

    public LiveData<List<PopularSearchItem>> getPopularSearchesLive() {
        return repository.getPopularSearches();
    }

    public LiveData<SearchState> getUiState()                      { return uiState; }
    public LiveData<List<String>> getSearchHistory()               { return history; }
    public LiveData<NetworkResult<List<Product>>> getSearchResults(){ return repository.getResults(); }
    public String getLastQuery()                                    { return lastQuery; }
    public SearchFilter getActiveFilter()                          { return activeFilter; }
    public String getActiveTab()                                    { return activeTab; }
}
