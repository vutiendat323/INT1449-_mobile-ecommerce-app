package com.example.app.ViewModel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModel;

import com.example.app.Data.Repository.FavoriteRepository;
import com.example.app.Domain.Model.Product;
import com.example.app.Util.NetworkResult;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FavoriteViewModel extends ViewModel {

    private final FavoriteRepository repository = new FavoriteRepository();
    private final MutableLiveData<Set<Long>> favoriteIds = new MutableLiveData<>(new HashSet<>());
    private final MutableLiveData<List<Product>> favoriteProducts = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> actionError = new MutableLiveData<>();

    private boolean observersAttached = false;

    private final Observer<NetworkResult<List<Product>>> productsObserver = result -> {
        if (result instanceof NetworkResult.Success) {
            List<Product> list = ((NetworkResult.Success<List<Product>>) result).getData();
            favoriteProducts.setValue(list);
            Set<Long> ids = new HashSet<>();
            for (Product p : list) ids.add(p.getId());
            favoriteIds.setValue(ids);
        } else if (result instanceof NetworkResult.Error) {
            actionError.setValue(((NetworkResult.Error<?>) result).getMessage());
        }
    };

    private final Observer<NetworkResult<Void>> actionObserver = result -> {
        if (result instanceof NetworkResult.Error) {
            actionError.setValue(((NetworkResult.Error<?>) result).getMessage());
        }
    };

    public void loadFavorites() {
        if (!observersAttached) {
            repository.getProducts().observeForever(productsObserver);
            repository.getActionStatus().observeForever(actionObserver);
            observersAttached = true;
        }
        repository.loadFavorites();
    }

    public void toggleFavorite(Product product) {
        Set<Long> currentIds = new HashSet<>(safeIds());
        List<Product> currentProducts = new ArrayList<>(safeProducts());

        if (currentIds.contains(product.getId())) {
            // Remove — optimistic update
            currentIds.remove(product.getId());
            currentProducts.removeIf(p -> p.getId() == product.getId());
            favoriteIds.setValue(currentIds);
            favoriteProducts.setValue(currentProducts);
            repository.removeFavorite(product.getId());
        } else {
            // Add — optimistic update
            currentIds.add(product.getId());
            currentProducts.add(product);
            favoriteIds.setValue(currentIds);
            favoriteProducts.setValue(currentProducts);
            repository.addFavorite(product.getId());
        }
    }

    private Set<Long> safeIds() {
        Set<Long> v = favoriteIds.getValue();
        return v != null ? v : new HashSet<>();
    }

    private List<Product> safeProducts() {
        List<Product> v = favoriteProducts.getValue();
        return v != null ? v : new ArrayList<>();
    }

    public LiveData<Set<Long>> getFavoriteIds() { return favoriteIds; }
    public LiveData<List<Product>> getFavoriteProducts() { return favoriteProducts; }
    public LiveData<String> getActionError() { return actionError; }

    @Override
    protected void onCleared() {
        super.onCleared();
        repository.getProducts().removeObserver(productsObserver);
        repository.getActionStatus().removeObserver(actionObserver);
    }
}
