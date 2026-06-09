package com.example.app.Fragment.Shop;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.example.app.Adapter.PopularSearchAdapter;
import com.example.app.Adapter.SpeciaProductlAdapter;
import com.example.app.Adapter.SuggestionAdapter;
import com.example.app.Data.Remote.Model.SuggestionItemResponse;
import com.example.app.Domain.Model.Product;
import com.example.app.Fragment.Dialog.FilterBottomSheetFragment;
import com.example.app.R;
import com.example.app.Util.NetworkResult;
import com.example.app.ViewModel.FavoriteViewModel;
import com.example.app.ViewModel.SearchViewModel;
import com.example.app.databinding.FragmentSearchBinding;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SearchFragment extends Fragment {

    // Pre-parsed colors — avoid repeated Color.parseColor() on every chip rebuild
    private static final int CHIP_TEXT_COLOR  = Color.parseColor("#1A1A1A");
    private static final int CHIP_CLOSE_COLOR = Color.parseColor("#8A8A8A");

    private FragmentSearchBinding binding;
    private SearchViewModel viewModel;
    private SpeciaProductlAdapter resultsAdapter;
    private SuggestionAdapter suggestionAdapter;
    private TextView[] tabViews;
    // Set when ShopActivity requests "browse latest" before this fragment's view exists.
    private boolean pendingBrowseLatest = false;

    private final Handler debounceHandler = new Handler(Looper.getMainLooper());
    private Runnable debounceRunnable;

    // Last-rendered history: skip full chip rebuild when list hasn't changed
    private List<String> lastRenderedHistory = Collections.emptyList();

    // Tab → sort key mapping
    private static final String[] TAB_KEYS = {"all", "latest", "popular", "cheapest"};

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentSearchBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(SearchViewModel.class);

        setupSearchBar();
        setupSuggestions();
        setupPopularSearch();
        setupResultsRecyclerView();
        setupTabs();

        FavoriteViewModel favoriteViewModel = new ViewModelProvider(requireActivity()).get(FavoriteViewModel.class);

        favoriteViewModel.getFavoriteIds().observe(getViewLifecycleOwner(), ids -> {
            resultsAdapter.setFavoriteIds(ids);
        });

        favoriteViewModel.getActionError().observe(getViewLifecycleOwner(), err -> {
            if (err != null) Toast.makeText(requireContext(), err, Toast.LENGTH_SHORT).show();
        });

        resultsAdapter.setFavoriteListener(favoriteViewModel::toggleFavorite);

        binding.btnBack.setOnClickListener(v -> {
            hideKeyboard();
            requireActivity().onBackPressed();
        });

        binding.btnFilter.setOnClickListener(v -> openFilter());
        binding.tvClearAll.setOnClickListener(v -> viewModel.clearHistory());

        // Observe UI state
        viewModel.getUiState().observe(getViewLifecycleOwner(), state -> {
            if (state == SearchViewModel.SearchState.INITIAL) {
                showInitial();
            } else {
                showResults();
            }
        });

        // Observe search history → rebuild chips
        viewModel.getSearchHistory().observe(getViewLifecycleOwner(), this::rebuildHistoryChips);

        // Observe search results
        viewModel.getSearchResults().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Loading) {
                binding.pbSearchResults.setVisibility(View.VISIBLE);
                binding.tvNoResults.setVisibility(View.GONE);
                binding.rvSearchResults.setVisibility(View.GONE);
            } else if (result instanceof NetworkResult.Success) {
                binding.pbSearchResults.setVisibility(View.GONE);
                List<Product> products = result.getData();
                if (products == null || products.isEmpty()) {
                    binding.tvNoResults.setVisibility(View.VISIBLE);
                    binding.rvSearchResults.setVisibility(View.GONE);
                } else {
                    binding.tvNoResults.setVisibility(View.GONE);
                    binding.rvSearchResults.setVisibility(View.VISIBLE);
                    resultsAdapter.setList(products);
                }
            } else if (result instanceof NetworkResult.Error) {
                binding.pbSearchResults.setVisibility(View.GONE);
                binding.tvNoResults.setVisibility(View.VISIBLE);
                binding.rvSearchResults.setVisibility(View.GONE);
                Toast.makeText(getContext(), result.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });

        // Apply a browse-latest request that arrived before the view was ready.
        if (pendingBrowseLatest) {
            pendingBrowseLatest = false;
            browseLatest();
        }
    }

    private void setupSearchBar() {
        binding.etSearch.setOnFocusChangeListener((v, hasFocus) ->
                binding.etSearch.setBackgroundResource(hasFocus
                        ? R.drawable.bg_search_bar_focused
                        : R.drawable.bg_search_bar));

        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                String query = s.toString().trim();
                if (query.isEmpty()) {
                    viewModel.onQueryCleared();
                    hideSuggestions();
                } else {
                    scheduleSuggestionFetch(query);
                }
            }
        });

        binding.etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideSuggestions();
                triggerSearch();
                return true;
            }
            return false;
        });
    }

    private void setupSuggestions() {
        suggestionAdapter = new SuggestionAdapter();
        // A product suggestion has an image + price → tapping it opens the
        // product detail screen directly (the user found the exact item),
        // not a text re-search.
        suggestionAdapter.setListener(item -> {
            hideSuggestions();
            hideKeyboard();
            openProductDetail(item);
        });
        binding.rvSuggestions.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvSuggestions.setAdapter(suggestionAdapter);

        viewModel.getSuggestions().observe(getViewLifecycleOwner(), items -> {
            if (items == null || items.isEmpty()) {
                // Only hide the card — do NOT call clearSuggestions() here,
                // that would setValue([]) → re-trigger this observer → infinite loop.
                binding.cardSuggestions.setVisibility(View.GONE);
            } else {
                suggestionAdapter.setItems(items);
                binding.cardSuggestions.setVisibility(View.VISIBLE);
            }
        });
    }

    /** Builds a partial Product from a suggestion and opens the detail screen.
     *  The detail fragment re-fetches full data (sizes/colors/images/description)
     *  by product id, so passing id + title + price + thumbnail is enough. */
    private void openProductDetail(SuggestionItemResponse item) {
        Product product = new Product();
        product.setId(item.getId());
        product.setTitle(item.getTitle());
        product.setPrice(item.getPrice());
        product.setOldPrice(item.getOldPrice() != null ? item.getOldPrice() : item.getPrice());
        ArrayList<String> pics = new ArrayList<>();
        if (item.getImageUrl() != null && !item.getImageUrl().isEmpty()) {
            pics.add(item.getImageUrl());
        }
        product.setPicUrl(pics);

        SearchFragmentDirections.ActionSearchFragmentToProductDetailFragment action =
                SearchFragmentDirections.actionSearchFragmentToProductDetailFragment(product);
        NavHostFragment.findNavController(SearchFragment.this).navigate(action);
    }

    private void scheduleSuggestionFetch(String query) {
        if (debounceRunnable != null) debounceHandler.removeCallbacks(debounceRunnable);
        debounceRunnable = () -> viewModel.fetchSuggestions(query);
        debounceHandler.postDelayed(debounceRunnable, 300);
    }

    private void hideSuggestions() {
        binding.cardSuggestions.setVisibility(View.GONE);
        viewModel.clearSuggestions();
    }

    /** Called by ShopActivity when navigating here via the Home search icon. */
    public void requestSearchFocus() {
        if (binding == null) return;
        binding.etSearch.requestFocus();
        InputMethodManager imm = (InputMethodManager)
                requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        imm.showSoftInput(binding.etSearch, InputMethodManager.SHOW_IMPLICIT);
    }

    private void setupPopularSearch() {
        PopularSearchAdapter popularAdapter = new PopularSearchAdapter(null);
        popularAdapter.setListener(name -> {
            binding.etSearch.setText(name);
            binding.etSearch.setSelection(name.length());
            viewModel.performSearch(name);
            hideKeyboard();
        });
        binding.rvPopularSearch.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPopularSearch.setAdapter(popularAdapter);
        binding.rvPopularSearch.setNestedScrollingEnabled(false);

        viewModel.getPopularSearchesLive().observe(getViewLifecycleOwner(), items -> {
            if (items != null) popularAdapter.updateData(items);
        });
    }

    private void setupResultsRecyclerView() {
        resultsAdapter = new SpeciaProductlAdapter();
        resultsAdapter.setListener(product -> {
            hideKeyboard();
            SearchFragmentDirections.ActionSearchFragmentToProductDetailFragment action =
                    SearchFragmentDirections.actionSearchFragmentToProductDetailFragment(product);
            NavHostFragment.findNavController(SearchFragment.this).navigate(action);
        });
        binding.rvSearchResults.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.rvSearchResults.setAdapter(resultsAdapter);
        binding.rvSearchResults.setNestedScrollingEnabled(false);
    }

    private void setupTabs() {
        tabViews = new TextView[]{
                binding.btnTabAll,
                binding.btnTabLatest,
                binding.btnTabPopular,
                binding.btnTabCheapest
        };
        for (int i = 0; i < tabViews.length; i++) {
            int idx = i;
            tabViews[i].setOnClickListener(v -> {
                selectTab(tabViews, idx);
                viewModel.changeTab(TAB_KEYS[idx]);
            });
        }
        // "All" selected by default (already set in XML)
    }

    /** Entry point from ShopActivity's Home "See All" → browse all latest products. */
    public void browseLatest() {
        if (binding == null || viewModel == null) {
            pendingBrowseLatest = true;
            return;
        }
        // Visually select the "Latest" tab (index 1) and browse with no keyword.
        if (tabViews != null) selectTab(tabViews, 1);
        binding.etSearch.setText("");
        hideSuggestions();
        hideKeyboard();
        viewModel.browseAll(TAB_KEYS[1]); // "latest"
    }

    private void selectTab(TextView[] tabs, int selectedIdx) {
        for (int i = 0; i < tabs.length; i++) {
            if (i == selectedIdx) {
                tabs[i].setBackgroundResource(R.drawable.bg_search_tab_selected);
                tabs[i].setTextColor(Color.WHITE);
            } else {
                tabs[i].setBackgroundResource(R.drawable.bg_search_tab_unselected);
                tabs[i].setTextColor(Color.parseColor("#8A8A8A"));
            }
        }
    }

    private void rebuildHistoryChips(List<String> history) {
        if (history == null) history = Collections.emptyList();

        // Skip full rebuild if list content hasn't changed
        if (history.equals(lastRenderedHistory)) return;
        lastRenderedHistory = new ArrayList<>(history);

        binding.cgLastSearch.removeAllViews();
        if (history.isEmpty()) {
            binding.tvNoHistory.setVisibility(View.VISIBLE);
            return;
        }
        binding.tvNoHistory.setVisibility(View.GONE);
        android.content.res.ColorStateList closeTint =
                android.content.res.ColorStateList.valueOf(CHIP_CLOSE_COLOR);
        for (String term : history) {
            Chip chip = new Chip(requireContext());
            chip.setText(term);
            chip.setCloseIconVisible(true);
            chip.setChipBackgroundColorResource(android.R.color.white);
            chip.setChipStrokeWidth(1.5f);
            chip.setChipStrokeColorResource(R.color.g_line);
            chip.setTextColor(CHIP_TEXT_COLOR);
            chip.setCloseIconTint(closeTint);
            chip.setOnCloseIconClickListener(v -> viewModel.removeHistoryItem(term));
            chip.setOnClickListener(v -> {
                binding.etSearch.setText(term);
                binding.etSearch.setSelection(term.length());
                viewModel.performSearch(term);
                hideKeyboard();
            });
            binding.cgLastSearch.addView(chip);
        }
    }


    private void openFilter() {
        FilterBottomSheetFragment sheet =
                FilterBottomSheetFragment.newInstance(viewModel.getActiveFilter());
        sheet.setCallback(filter -> viewModel.applyFilter(filter));
        sheet.show(getParentFragmentManager(), "filter_sheet");
    }

    private void triggerSearch() {
        String query = binding.etSearch.getText().toString().trim();
        if (!query.isEmpty()) {
            viewModel.performSearch(query);
        }
        hideSuggestions();
        hideKeyboard();
    }

    private void showInitial() {
        binding.scrollInitial.setVisibility(View.VISIBLE);
        binding.scrollResults.setVisibility(View.GONE);
        binding.btnFilter.setVisibility(View.GONE);
    }

    private void showResults() {
        binding.scrollInitial.setVisibility(View.GONE);
        binding.scrollResults.setVisibility(View.VISIBLE);
        binding.btnFilter.setVisibility(View.VISIBLE);
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager)
                requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        View focused = requireActivity().getCurrentFocus();
        if (focused != null) imm.hideSoftInputFromWindow(focused.getWindowToken(), 0);
    }


    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (debounceRunnable != null) debounceHandler.removeCallbacks(debounceRunnable);
        lastRenderedHistory = Collections.emptyList();
        binding = null;
    }
}
