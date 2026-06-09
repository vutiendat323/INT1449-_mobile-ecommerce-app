package com.example.app.Fragment.Shop;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.viewpager2.widget.ViewPager2;

import com.example.app.Adapter.CategoryBannerAdapter;
import com.example.app.Adapter.SpeciaProductlAdapter;
import com.example.app.Domain.Model.Product;
import com.example.app.R;
import com.example.app.UI.Activity.ShopActivity;
import com.example.app.Util.ViewPager2TouchHelper;
import com.example.app.ViewModel.FavoriteViewModel;
import com.example.app.ViewModel.ListItemViewModel;
import com.example.app.databinding.FragmentListItemsBinding;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ListItemsFragment extends Fragment {

    private FragmentListItemsBinding binding;
    private ListItemViewModel viewModel;
    private FavoriteViewModel favoriteViewModel;
    // Latest favorite product ids — applied to every adapter we build
    private Set<Long> favoriteIds = new HashSet<>();

    private static final int TAB_MAIN = 0;
    private static final int TAB_ALL  = 1;
    private static final int TAB_BEST = 2;
    private int currentTab = TAB_MAIN;

    private long categoryId = -1;

    // Tab indicator positions (relative to FrameLayout that contains tabIndicator)
    private final float[] tabX = new float[3];
    private final int[]   tabW = new int[3];
    private boolean tabMeasured = false;

    // Banner auto-scroll
    private final Handler bannerHandler  = new Handler(Looper.getMainLooper());
    private int bannerPageCount = 0;
    private final Runnable bannerRunnable = new Runnable() {
        @Override
        public void run() {
            if (binding == null || bannerPageCount == 0) return;
            int next = (binding.vpBanner.getCurrentItem() + 1) % bannerPageCount;
            binding.vpBanner.setCurrentItem(next, true);
            bannerHandler.postDelayed(this, 3000);
        }
    };

    // Banner page-indicator dots — built once, then smoothly morphed (matches Home).
    private final java.util.List<View> bannerDots = new java.util.ArrayList<>();
    private int bannerActiveDot = 0;
    private int bdotActiveW, bdotInactiveW, bdotColorActive, bdotColorInactive;
    private android.animation.ValueAnimator bannerDotAnimator;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentListItemsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupTopBar();
        setupTabs();

        if (getArguments() != null) {
            ListItemsFragmentArgs args = ListItemsFragmentArgs.fromBundle(getArguments());
            binding.tvTitle.setText(args.getCategory().getTitle());
            categoryId = args.getCategory().getId();
            viewModel = new ViewModelProvider(this).get(ListItemViewModel.class);
            // Activity-scoped so favorites stay in sync across tabs/screens
            favoriteViewModel = new ViewModelProvider(requireActivity()).get(FavoriteViewModel.class);
            setupFavorites();
            initList(categoryId);
        }

        // Measure tab indicator positions after first layout pass
        binding.getRoot().post(this::measureTabPositions);
    }

    // ── Top bar ───────────────────────────────────────────────────────────────

    private void setupTopBar() {
        binding.ivBack.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        binding.ivCart.setOnClickListener(v -> {
            if (requireActivity() instanceof ShopActivity) {
                ((ShopActivity) requireActivity()).navigateToCartTab();
            }
        });
    }

    // ── Tabs ──────────────────────────────────────────────────────────────────

    private void setupTabs() {
        binding.tabMainContainer.setOnClickListener(v -> selectTab(TAB_MAIN));
        binding.tabAllContainer.setOnClickListener(v  -> selectTab(TAB_ALL));
        binding.tabBestContainer.setOnClickListener(v -> selectTab(TAB_BEST));
    }

    private void measureTabPositions() {
        if (binding == null) return;

        View indicatorParent = (View) binding.tabIndicator.getParent();
        int[] parentOrigin = new int[2];
        indicatorParent.getLocationInWindow(parentOrigin);

        TextView[] labels = {binding.tabMain, binding.tabAll, binding.tabBest};
        for (int i = 0; i < 3; i++) {
            // Measure real rendered text width (excludes TextView padding)
            float textPx = labels[i].getPaint().measureText(labels[i].getText().toString());
            int viewW    = labels[i].getWidth();

            int[] loc = new int[2];
            labels[i].getLocationInWindow(loc);
            // Center the indicator on the text, not on the view
            tabX[i] = (loc[0] - parentOrigin[0]) + (viewW - textPx) / 2f;
            tabW[i] = (int) textPx;
        }

        tabMeasured = true;

        // Snap indicator to current tab without animation.
        // Width is expressed via scaleX (a GPU transform) so the slide animation
        // never mutates layout params / triggers a layout pass per frame.
        binding.tabIndicator.setPivotX(0f);
        int baseW = binding.tabIndicator.getWidth();
        if (baseW > 0) {
            binding.tabIndicator.setScaleX((float) tabW[currentTab] / baseW);
        }
        binding.tabIndicator.setTranslationX(tabX[currentTab]);
    }

    private void selectTab(int tab) {
        int prev = currentTab;
        currentTab = tab;

        // Update text styles
        styleTab(binding.tabMain, tab == TAB_MAIN);
        styleTab(binding.tabAll,  tab == TAB_ALL);
        styleTab(binding.tabBest, tab == TAB_BEST);

        // Slide indicator
        if (tabMeasured) slideIndicatorTo(tab);

        // Re-fetch with appropriate sort when switching between All Products / Best Sellers
        if (prev != tab && categoryId >= 0 && viewModel != null) {
            if (tab == TAB_ALL) {
                viewModel.getProductsByCategory(categoryId, "newest");
            } else if (tab == TAB_BEST) {
                viewModel.getProductsByCategory(categoryId, "rating");
            }
        }

        // Show/hide content with fade
        showTabContent(tab);
    }

    /**
     * Swaps the visible content for {@code tab} with a fade — WITHOUT any data
     * re-fetch. Used both by {@link #selectTab(int)} and by the data observer when
     * results arrive, so refreshing the view never re-triggers a network load.
     */
    private void showTabContent(int tab) {
        View show = (tab == TAB_MAIN) ? binding.contentMain : binding.rvAllItems;
        View hide = (tab == TAB_MAIN) ? binding.rvAllItems  : binding.contentMain;

        hide.clearAnimation();
        hide.setVisibility(View.GONE);
        hide.setAlpha(1f);

        if (show.getVisibility() != View.VISIBLE) {
            show.setAlpha(0f);
            show.setVisibility(View.VISIBLE);
            show.animate()
                    .alpha(1f)
                    .setDuration(220)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
    }

    private void styleTab(TextView tv, boolean active) {
        tv.setTextColor(active
                ? getResources().getColor(R.color.kutuku_primary, null)
                : getResources().getColor(R.color.kutuku_text_secondary, null));
        tv.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
    }

    private void slideIndicatorTo(int tab) {
        int baseW = binding.tabIndicator.getWidth();
        float targetScaleX = baseW > 0 ? (float) tabW[tab] / baseW : binding.tabIndicator.getScaleX();

        // translationX + scaleX are hardware-accelerated transforms applied on the
        // render thread, so the underline slides smoothly without forcing a layout
        // pass each frame (the old per-frame setLayoutParams was the source of the lag).
        binding.tabIndicator.animate()
                .translationX(tabX[tab])
                .scaleX(targetScaleX)
                .setDuration(220)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    // ── Banner ────────────────────────────────────────────────────────────────

    private void setupBanner(List<Product> products) {
        int count = Math.min(products.size(), 5);
        bannerPageCount = count;

        String title = binding.tvTitle.getText().toString();
        binding.vpBanner.setAdapter(
                new CategoryBannerAdapter(products.subList(0, count), title));
        binding.vpBanner.setOffscreenPageLimit(1);
        ViewPager2TouchHelper.fixNestedScrolling(binding.vpBanner);

        buildBannerDots(count);

        binding.vpBanner.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                animateBannerDotsTo(position % count);
            }
        });

        bannerHandler.removeCallbacks(bannerRunnable);
        bannerHandler.postDelayed(bannerRunnable, 3000);
    }

    /** Builds the dot views once. The active pill is then animated in {@link #animateBannerDotsTo(int)}. */
    private void buildBannerDots(int count) {
        if (binding == null) return;
        float d           = getResources().getDisplayMetrics().density;
        bdotActiveW       = (int) (20 * d);
        bdotInactiveW     = (int) (8  * d);
        int dotH          = (int) (8  * d);
        int margin        = (int) (4  * d);
        bdotColorActive   = Color.parseColor("#4B47CC");
        bdotColorInactive = Color.parseColor("#D9D9D9");

        binding.llBannerDots.removeAllViews();
        bannerDots.clear();
        bannerActiveDot = 0;

        for (int i = 0; i < count; i++) {
            boolean active = (i == 0);
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(active ? bdotActiveW : bdotInactiveW, dotH);
            lp.setMargins(margin, 0, margin, 0);
            View dot = new View(requireContext());
            dot.setLayoutParams(lp);
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.RECTANGLE);
            shape.setCornerRadius(50f);
            shape.setColor(active ? bdotColorActive : bdotColorInactive);
            dot.setBackground(shape);
            binding.llBannerDots.addView(dot);
            bannerDots.add(dot);
        }
    }

    /** Smoothly morphs the active dot into a pill (and the previous back to a circle),
     *  fading colours in step — the same effect Home uses, instead of a hard rebuild. */
    private void animateBannerDotsTo(int newActive) {
        if (binding == null || bannerDots.isEmpty()) return;
        if (newActive < 0 || newActive >= bannerDots.size() || newActive == bannerActiveDot) return;

        final int prevActive = bannerActiveDot;
        bannerActiveDot = newActive;

        final int size = bannerDots.size();
        final int[] startW = new int[size];
        final int[] endW   = new int[size];
        for (int i = 0; i < size; i++) {
            startW[i] = bannerDots.get(i).getLayoutParams().width;
            endW[i]   = (i == newActive) ? bdotActiveW : bdotInactiveW;
        }

        if (bannerDotAnimator != null) bannerDotAnimator.cancel();
        final android.animation.ArgbEvaluator argb = new android.animation.ArgbEvaluator();
        bannerDotAnimator = android.animation.ValueAnimator.ofFloat(0f, 1f);
        bannerDotAnimator.setDuration(280);
        bannerDotAnimator.setInterpolator(new DecelerateInterpolator());
        bannerDotAnimator.addUpdateListener(anim -> {
            if (binding == null) return;
            float t = (float) anim.getAnimatedValue();
            for (int i = 0; i < size; i++) {
                View dot = bannerDots.get(i);
                ViewGroup.LayoutParams plp = dot.getLayoutParams();
                plp.width = (int) (startW[i] + (endW[i] - startW[i]) * t);
                dot.setLayoutParams(plp);
                if (dot.getBackground() instanceof GradientDrawable) {
                    GradientDrawable bg = (GradientDrawable) dot.getBackground();
                    if (i == newActive) {
                        bg.setColor((int) argb.evaluate(t, bdotColorInactive, bdotColorActive));
                    } else if (i == prevActive) {
                        bg.setColor((int) argb.evaluate(t, bdotColorActive, bdotColorInactive));
                    }
                }
            }
        });
        bannerDotAnimator.start();
    }

    // ── Data ──────────────────────────────────────────────────────────────────

    private void initList(long id) {
        binding.pbItems.setVisibility(View.VISIBLE);
        binding.contentMain.setVisibility(View.GONE);
        binding.rvAllItems.setVisibility(View.GONE);
        binding.llEmpty.setVisibility(View.GONE);

        viewModel.getProductsData().observe(getViewLifecycleOwner(), response -> {
            if (response == null) return;

            // Loading — show spinner, keep existing content visible (no flicker)
            if (response instanceof com.example.app.Util.NetworkResult.Loading) {
                binding.pbItems.setVisibility(View.VISIBLE);
                binding.llEmpty.setVisibility(View.GONE);
                return;
            }

            binding.pbItems.setVisibility(View.GONE);

            List<Product> products = response.getData();
            if (products != null && !products.isEmpty()) {
                // Rebuild banner only on first load
                if (bannerPageCount == 0) {
                    setupBanner(products);
                }

                // Always keep both grids populated so switching tabs is instant
                if (binding.rvItems.getAdapter() == null || currentTab == TAB_MAIN) {
                    binding.rvItems.setLayoutManager(new GridLayoutManager(requireContext(), 2));
                    binding.rvItems.setAdapter(makeAdapter(products));
                }
                binding.rvAllItems.setLayoutManager(new GridLayoutManager(requireContext(), 2));
                binding.rvAllItems.setAdapter(makeAdapter(products));

                // Force-show the current tab (resets visibility from GONE loading
                // state) WITHOUT re-fetching — calling selectTab() here would re-run
                // its sort fetch and loop Loading→Success endlessly on All/Best tabs.
                showTabContent(currentTab);

                binding.llEmpty.setVisibility(View.GONE);
            } else {
                // Only show empty if we truly got an empty list (not Loading)
                if (response instanceof com.example.app.Util.NetworkResult.Success) {
                    binding.contentMain.setVisibility(View.GONE);
                    binding.rvAllItems.setVisibility(View.GONE);
                    binding.llEmpty.setVisibility(View.VISIBLE);
                }
            }
        });

        // Initial load uses newest sort — populates both Main and All Products tabs
        viewModel.getProductsByCategory(id, "newest");
    }

    private SpeciaProductlAdapter makeAdapter(List<Product> products) {
        SpeciaProductlAdapter adapter = new SpeciaProductlAdapter(products);
        adapter.setListener(product -> NavHostFragment.findNavController(ListItemsFragment.this)
                .navigate(ListItemsFragmentDirections
                        .actionListItemsFragmentToProductDetailFragment(product)));
        // Wire favorite toggle + reflect current favorite state on the heart icons
        if (favoriteViewModel != null) {
            adapter.setFavoriteListener(favoriteViewModel::toggleFavorite);
            adapter.setFavoriteIds(favoriteIds);
        }
        return adapter;
    }

    // ── Favorites ───────────────────────────────────────────────────────────────

    private void setupFavorites() {
        favoriteViewModel.getFavoriteIds().observe(getViewLifecycleOwner(), ids -> {
            favoriteIds = ids != null ? ids : new HashSet<>();
            if (binding == null) return;
            // Keep both grids (Main + All/Best) in sync with the latest favorites
            if (binding.rvItems.getAdapter() instanceof SpeciaProductlAdapter) {
                ((SpeciaProductlAdapter) binding.rvItems.getAdapter()).setFavoriteIds(favoriteIds);
            }
            if (binding.rvAllItems.getAdapter() instanceof SpeciaProductlAdapter) {
                ((SpeciaProductlAdapter) binding.rvAllItems.getAdapter()).setFavoriteIds(favoriteIds);
            }
        });

        favoriteViewModel.getActionError().observe(getViewLifecycleOwner(), err -> {
            if (err != null) Toast.makeText(requireContext(), err, Toast.LENGTH_SHORT).show();
        });
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    @Override
    public void onResume() {
        super.onResume();
        if (bannerPageCount > 0) bannerHandler.postDelayed(bannerRunnable, 3000);
    }

    @Override
    public void onPause() {
        super.onPause();
        bannerHandler.removeCallbacks(bannerRunnable);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        bannerHandler.removeCallbacks(bannerRunnable);
        if (bannerDotAnimator != null) {
            bannerDotAnimator.cancel();
            bannerDotAnimator = null;
        }
        bannerDots.clear();
        binding = null;
    }
}
