package com.example.app.Fragment.Shop;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.app.Adapter.SpeciaProductlAdapter;
import com.example.app.Domain.Model.Product;
import com.example.app.ViewModel.FavoriteViewModel;
import com.example.app.databinding.FragmentFavoriteBinding;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class FavoriteFragment extends Fragment {

    private FragmentFavoriteBinding binding;
    private FavoriteViewModel viewModel;
    private SpeciaProductlAdapter adapter;
    private List<Product> allFavoriteProducts = new ArrayList<>();
    private int currentTabIndex = 0;
    private String currentQuery = "";

    private static final String[] TAB_KEYS = {"all", "latest", "popular", "cheapest"};

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentFavoriteBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(FavoriteViewModel.class);
        adapter = new SpeciaProductlAdapter();

        binding.rvFavorites.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.rvFavorites.setAdapter(adapter);

        adapter.setListener(product -> {
            FavoriteFragmentDirections.ActionFavoriteFragmentToProductDetailFragment action =
                    FavoriteFragmentDirections.actionFavoriteFragmentToProductDetailFragment(product);
            NavHostFragment.findNavController(FavoriteFragment.this).navigate(action);
        });

        adapter.setFavoriteListener(viewModel::toggleFavorite);

        setupTabs();
        setupSearch();

        viewModel.getFavoriteProducts().observe(getViewLifecycleOwner(), products -> {
            allFavoriteProducts = products != null ? products : new ArrayList<>();
            applySortForTab(currentTabIndex);
        });

        viewModel.getFavoriteIds().observe(getViewLifecycleOwner(), ids -> {
            adapter.setFavoriteIds(ids);
        });

        viewModel.getActionError().observe(getViewLifecycleOwner(), err -> {
            if (err != null) Toast.makeText(requireContext(), err, Toast.LENGTH_SHORT).show();
        });

        viewModel.loadFavorites();
    }

    private void setupTabs() {
        TextView[] tabs = {
                binding.btnTabAll,
                binding.btnTabLatest,
                binding.btnTabPopular,
                binding.btnTabCheapest
        };
        selectTab(tabs, 0);
        for (int i = 0; i < tabs.length; i++) {
            int idx = i;
            tabs[i].setOnClickListener(v -> {
                currentTabIndex = idx;
                selectTab(tabs, idx);
                applySortForTab(idx);
            });
        }
    }

    private void setupSearch() {
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                currentQuery = s.toString().trim().toLowerCase();
                applySortForTab(currentTabIndex);
            }
        });
    }

    private void applySortForTab(int tabIndex) {
        if (allFavoriteProducts == null) return;
        List<Product> filtered = new ArrayList<>();
        for (Product p : allFavoriteProducts) {
            if (currentQuery.isEmpty() || (p.getTitle() != null &&
                    p.getTitle().toLowerCase().contains(currentQuery))) {
                filtered.add(p);
            }
        }
        List<Product> sorted = new ArrayList<>(filtered);
        switch (tabIndex) {
            case 1: // Latest — sort by id descending
                sorted.sort((a, b) -> Long.compare(b.getId(), a.getId()));
                break;
            case 2: // Most Popular — sort by rating descending
                sorted.sort((a, b) -> Double.compare(b.getRating(), a.getRating()));
                break;
            case 3: // Cheapest — sort by price ascending
                sorted.sort(Comparator.comparingDouble(Product::getPrice));
                break;
            default: // All — original server order
                break;
        }
        adapter.setList(sorted);
        updateEmptyState(sorted.isEmpty());
    }

    private void updateEmptyState(boolean isEmpty) {
        if (binding == null) return;
        binding.emptyState.setVisibility(isEmpty ? android.view.View.VISIBLE : android.view.View.GONE);
        binding.rvFavorites.setVisibility(isEmpty ? android.view.View.GONE : android.view.View.VISIBLE);
    }

    private void selectTab(TextView[] tabs, int selected) {
        for (int i = 0; i < tabs.length; i++) {
            if (i == selected) {
                tabs[i].setBackgroundResource(com.example.app.R.drawable.bg_search_tab_selected);
                tabs[i].setTextColor(0xFFFFFFFF);
                tabs[i].setTypeface(null, android.graphics.Typeface.BOLD);
            } else {
                tabs[i].setBackgroundResource(com.example.app.R.drawable.bg_search_tab_unselected);
                tabs[i].setTextColor(0xFF8A8A8A);
                tabs[i].setTypeface(null, android.graphics.Typeface.NORMAL);
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
