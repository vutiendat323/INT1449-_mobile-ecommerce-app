package com.example.app.Fragment.Shop;

import android.animation.ValueAnimator;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.CompositePageTransformer;
import androidx.viewpager2.widget.MarginPageTransformer;

import com.example.app.R;
import com.example.app.Adapter.CategoryAdapter;
import com.example.app.Adapter.CategoryCardAdapter;
import com.example.app.Adapter.SliderAdapter;
import com.example.app.Adapter.SpeciaProductlAdapter;
import com.example.app.Domain.Model.Banner;
import com.example.app.Domain.Model.Category;
import com.example.app.Domain.Model.User;
import com.example.app.Util.NetworkResult;
import com.example.app.Util.ViewPager2TouchHelper;
import com.example.app.ViewModel.AccountViewModel;
import com.example.app.ViewModel.FavoriteViewModel;
import com.example.app.ViewModel.HomeViewModel;
import com.example.app.ViewModel.NotificationViewModel;
import com.example.app.databinding.FragmentHomeBinding;

import java.util.ArrayList;

public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private HomeViewModel homeViewModel;
    private AccountViewModel accountViewModel;
    private NotificationViewModel notificationViewModel;
    private SpeciaProductlAdapter specialAdapter;
    private boolean isHomeTab = true;
    private float homeIndicatorX = 0f;
    private float catIndicatorX = 0f;
    private int homeIndicatorW = 0;
    private int catIndicatorW = 0;

    // Banner page-indicator dots — built once, then animated between states
    private final java.util.List<android.view.View> sliderDots = new java.util.ArrayList<>();
    private int activeDotIndex = 0;
    private int dotActiveW, dotInactiveW, dotColorActive, dotColorInactive;
    private android.animation.ValueAnimator dotAnimator;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Reset tab state each time the view is recreated (fragment survives but view doesn't)
        isHomeTab = true;

        homeViewModel = new ViewModelProvider(this).get(HomeViewModel.class);
        accountViewModel = new ViewModelProvider(requireActivity()).get(AccountViewModel.class);

        accountViewModel.getProfileData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                User user = result.getData();
                if (user != null) {
                    binding.tvUserName.setText(getString(R.string.home_greeting, user.getUsername()));
                    if (user.getImage() != null && !user.getImage().isEmpty()) {
                        com.bumptech.glide.Glide.with(this)
                                .load(user.getImage())
                                .circleCrop()
                                .placeholder(R.drawable.profile)
                                .error(R.drawable.profile)
                                .into(binding.ivProfile);
                    }
                }
            }
        });

        binding.tabHomeContainer.setOnClickListener(v -> switchTab(true));
        binding.tabCategoryContainer.setOnClickListener(v -> switchTab(false));

        binding.ivSearch.setOnClickListener(v -> {
            if (requireActivity() instanceof com.example.app.UI.Activity.ShopActivity) {
                ((com.example.app.UI.Activity.ShopActivity) requireActivity()).navigateToSearchTab();
            }
        });

        binding.ivBellIcon.setOnClickListener(v ->
                NavHostFragment.findNavController(HomeFragment.this)
                        .navigate(R.id.action_homeFragment_to_notificationFragment));

        // "See All" on New Arrivals → browse all latest products in the Search tab.
        binding.tvSeeAll.setOnClickListener(v -> {
            if (requireActivity() instanceof com.example.app.UI.Activity.ShopActivity) {
                ((com.example.app.UI.Activity.ShopActivity) requireActivity()).openNewArrivals();
            }
        });

        // Bell badge: show the dot only when there are unread notifications.
        // Activity-scoped so the NotificationFragment shares the same state — marking
        // notifications read there updates this dot the next time Home reloads it.
        notificationViewModel = new ViewModelProvider(requireActivity()).get(NotificationViewModel.class);
        notificationViewModel.getListData().observe(getViewLifecycleOwner(), result -> {
            if (binding == null) return;
            if (result instanceof NetworkResult.Success && result.getData() != null) {
                boolean hasUnread = result.getData().getUnreadCount() > 0;
                binding.vNotificationDot.setVisibility(hasUnread ? View.VISIBLE : View.GONE);
            }
        });

        initCategory();
        initSlider();
        initSpecialProducts();
        setupPullToRefresh();

        specialAdapter.setListener(product -> {
            HomeFragmentDirections.ActionHomeFragmentToProductDetailFragment action =
                    HomeFragmentDirections.actionHomeFragmentToProductDetailFragment(product);

            NavHostFragment.findNavController(HomeFragment.this).navigate(action);
        });

        binding.getRoot().post(() -> {
            if (binding == null) return;
            float density = getResources().getDisplayMetrics().density;
            int padPx = (int) (density * 20);
            android.view.View parent = (android.view.View) binding.indicatorSlider.getParent();
            int totalW = parent.getWidth();
            float tabHalfW = (totalW - padPx * 2) / 2f;

            float homeTextPx = binding.tabHome.getPaint()
                    .measureText(binding.tabHome.getText().toString());
            float catTextPx = binding.tabCategory.getPaint()
                    .measureText(binding.tabCategory.getText().toString());
            int extraPx = (int) (density * 16);

            homeIndicatorW = (int) homeTextPx + extraPx;
            catIndicatorW = (int) catTextPx + extraPx;
            homeIndicatorX = padPx + tabHalfW / 2f - homeIndicatorW / 2f;
            catIndicatorX = padPx + tabHalfW + tabHalfW / 2f - catIndicatorW / 2f;

            android.view.ViewGroup.LayoutParams p = binding.indicatorSlider.getLayoutParams();
            p.width = homeIndicatorW;
            binding.indicatorSlider.setLayoutParams(p);
            binding.indicatorSlider.setTranslationX(homeIndicatorX);
        });

    }

    private void switchTab(boolean isHome) {
        if (isHomeTab == isHome) return;
        isHomeTab = isHome;

        View entering = isHome ? binding.contentHome : binding.contentCategory;
        View leaving  = isHome ? binding.contentCategory : binding.contentHome;

        entering.setAlpha(0f);
        entering.setVisibility(View.VISIBLE);
        entering.animate()
                .alpha(1f)
                .setDuration(250)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        leaving.animate()
                .alpha(0f)
                .setDuration(200)
                .setInterpolator(new AccelerateInterpolator())
                .withEndAction(() -> {
                    leaving.setVisibility(View.GONE);
                    leaving.setAlpha(1f);
                })
                .start();

        if (isHome) {
            binding.tabHome.setTypeface(binding.tabHome.getTypeface(), Typeface.BOLD);
            binding.tabHome.setTextColor(Color.parseColor("#1A1A1A"));
            binding.tabCategory.setTypeface(
                    Typeface.create(binding.tabCategory.getTypeface(), Typeface.NORMAL));
            binding.tabCategory.setTextColor(Color.parseColor("#8A8A8A"));
        } else {
            binding.tabCategory.setTypeface(binding.tabCategory.getTypeface(), Typeface.BOLD);
            binding.tabCategory.setTextColor(Color.parseColor("#1A1A1A"));
            binding.tabHome.setTypeface(
                    Typeface.create(binding.tabHome.getTypeface(), Typeface.NORMAL));
            binding.tabHome.setTextColor(Color.parseColor("#8A8A8A"));
        }

        float targetX = isHome ? homeIndicatorX : catIndicatorX;
        int   targetW = isHome ? homeIndicatorW  : catIndicatorW;

        binding.indicatorSlider.animate()
                .translationX(targetX)
                .setDuration(260)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        ValueAnimator widthAnim = ValueAnimator.ofInt(
                binding.indicatorSlider.getWidth(), targetW);
        widthAnim.setDuration(260);
        widthAnim.setInterpolator(new DecelerateInterpolator());
        widthAnim.addUpdateListener(anim -> {
            if (binding == null) return;
            android.view.ViewGroup.LayoutParams p = binding.indicatorSlider.getLayoutParams();
            p.width = (int) anim.getAnimatedValue();
            binding.indicatorSlider.setLayoutParams(p);
        });
        widthAnim.start();
    }

    private void initCategory() {
        binding.pbCategory.setVisibility(View.VISIBLE);

        homeViewModel.getCategory().observe(getViewLifecycleOwner(), category -> {
            if (category != null && !category.isEmpty()) {

                binding.rvCategories.setLayoutManager(new LinearLayoutManager(getContext()));

                binding.rvCategories.setAdapter(new CategoryCardAdapter(category, new CategoryListener() {
                    @Override
                    public void onClickToListOfItem(Category category) {
                        HomeFragmentDirections.ActionHomeFragmentToListItemsFragment action =
                                HomeFragmentDirections.actionHomeFragmentToListItemsFragment(category);

                        if (getView() != null) {
                            NavHostFragment.findNavController(HomeFragment.this).navigate(action);
                        }
                    }
                }));

                binding.rvCategories.setNestedScrollingEnabled(true);

                binding.pbCategory.setVisibility(View.GONE);
            }
        });
    }

    private void initSpecialProducts() {
        specialAdapter = new SpeciaProductlAdapter();

        binding.rvPopular.setLayoutManager(new GridLayoutManager(getContext(), 2));
        binding.rvPopular.setAdapter(specialAdapter);

        // Start shimmer animation immediately
        binding.shimmerProducts.startShimmer();

        homeViewModel.getSpecialProductsData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Loading) {
                binding.shimmerProducts.setVisibility(View.VISIBLE);
                binding.shimmerProducts.startShimmer();
                binding.rvPopular.setVisibility(View.GONE);
                binding.pbPopular.setVisibility(View.GONE);
            } else if (result instanceof NetworkResult.Success) {
                binding.shimmerProducts.stopShimmer();
                binding.shimmerProducts.setVisibility(View.GONE);
                binding.pbPopular.setVisibility(View.GONE);
                binding.rvPopular.setVisibility(View.VISIBLE);
                if (result.getData() != null) {
                    specialAdapter.setList(result.getData());
                }
            } else if (result instanceof NetworkResult.Error) {
                binding.shimmerProducts.stopShimmer();
                binding.shimmerProducts.setVisibility(View.GONE);
                binding.pbPopular.setVisibility(View.GONE);
                binding.rvPopular.setVisibility(View.VISIBLE);
                Toast.makeText(getContext(), result.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });

        FavoriteViewModel favoriteViewModel = new ViewModelProvider(requireActivity()).get(FavoriteViewModel.class);

        favoriteViewModel.getFavoriteIds().observe(getViewLifecycleOwner(), ids -> {
            specialAdapter.setFavoriteIds(ids);
        });

        favoriteViewModel.getActionError().observe(getViewLifecycleOwner(), err -> {
            if (err != null) Toast.makeText(requireContext(), err, Toast.LENGTH_SHORT).show();
        });

        specialAdapter.setFavoriteListener(favoriteViewModel::toggleFavorite);
    }

    private void setupPullToRefresh() {
        binding.swipeRefreshHome.setColorSchemeResources(R.color.kutuku_primary);
        binding.swipeRefreshHome.setOnRefreshListener(() -> {
            homeViewModel.reloadAll();
            // Stop indicator after brief delay — actual data callbacks handle UI updates
            binding.swipeRefreshHome.postDelayed(
                    () -> binding.swipeRefreshHome.setRefreshing(false), 1500);
        });
    }

    private void initSlider() {
        binding.pbSlider.setVisibility(View.VISIBLE);
        homeViewModel.loadBanner().observe(getViewLifecycleOwner(), bannerModels -> {
            if (bannerModels != null && !bannerModels.isEmpty()) {
                banners(bannerModels);
                binding.pbSlider.setVisibility(View.GONE);
            }
        });
    }

    private void banners(ArrayList<Banner> bannerModels) {
        binding.viewPagerSlider.setAdapter(new SliderAdapter(bannerModels, binding.viewPagerSlider));
        binding.viewPagerSlider.setOffscreenPageLimit(3);
        ViewPager2TouchHelper.fixNestedScrolling(binding.viewPagerSlider);

        int displayDots = Math.max(bannerModels.size(), 3);
        buildSliderDots(displayDots);
        binding.viewPagerSlider.registerOnPageChangeCallback(new androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                int active = bannerModels.size() > 0 ? position % bannerModels.size() : 0;
                animateSliderDotsTo(active);
            }
        });
    }

    /** Build the dot views once. The active pill is then animated in {@link #animateSliderDotsTo(int)}. */
    private void buildSliderDots(int count) {
        if (binding == null) return;
        float d = getResources().getDisplayMetrics().density;
        dotActiveW   = (int) (20 * d);
        dotInactiveW = (int) (8 * d);
        int dotH     = (int) (8 * d);
        int margin   = (int) (5 * d);
        dotColorActive   = android.graphics.Color.parseColor("#4B47CC");
        dotColorInactive = android.graphics.Color.parseColor("#D9D9D9");

        binding.llSliderDots.removeAllViews();
        sliderDots.clear();
        activeDotIndex = 0;

        for (int i = 0; i < Math.min(count, 5); i++) {
            boolean active = (i == 0);
            android.widget.LinearLayout.LayoutParams params =
                    new android.widget.LinearLayout.LayoutParams(
                            active ? dotActiveW : dotInactiveW, dotH);
            params.setMargins(margin, 0, margin, 0);
            android.view.View dot = new android.view.View(requireContext());
            dot.setLayoutParams(params);
            android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
            shape.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
            shape.setCornerRadius(50f);
            shape.setColor(active ? dotColorActive : dotColorInactive);
            dot.setBackground(shape);
            binding.llSliderDots.addView(dot);
            sliderDots.add(dot);
        }
    }

    /**
     * Smoothly morphs the indicator: the new dot grows into a pill and fades to the
     * accent color while the previous one shrinks back to a circle. Replaces the old
     * rebuild-every-page approach that snapped instantly (the "stiff" feeling).
     */
    private void animateSliderDotsTo(int newActive) {
        if (binding == null || sliderDots.isEmpty()) return;
        if (newActive < 0 || newActive >= sliderDots.size() || newActive == activeDotIndex) return;

        final int prevActive = activeDotIndex;
        activeDotIndex = newActive;

        final int size = sliderDots.size();
        final int[] startW = new int[size];
        final int[] endW   = new int[size];
        for (int i = 0; i < size; i++) {
            startW[i] = sliderDots.get(i).getLayoutParams().width;
            endW[i]   = (i == newActive) ? dotActiveW : dotInactiveW;
        }

        if (dotAnimator != null) dotAnimator.cancel();
        final android.animation.ArgbEvaluator argb = new android.animation.ArgbEvaluator();
        dotAnimator = android.animation.ValueAnimator.ofFloat(0f, 1f);
        dotAnimator.setDuration(280);
        dotAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator());
        dotAnimator.addUpdateListener(anim -> {
            if (binding == null) return;
            float t = (float) anim.getAnimatedValue();
            for (int i = 0; i < size; i++) {
                android.view.View dot = sliderDots.get(i);
                android.view.ViewGroup.LayoutParams lp = dot.getLayoutParams();
                lp.width = (int) (startW[i] + (endW[i] - startW[i]) * t);
                dot.setLayoutParams(lp);
                if (dot.getBackground() instanceof android.graphics.drawable.GradientDrawable) {
                    android.graphics.drawable.GradientDrawable bg =
                            (android.graphics.drawable.GradientDrawable) dot.getBackground();
                    if (i == newActive) {
                        bg.setColor((int) argb.evaluate(t, dotColorInactive, dotColorActive));
                    } else if (i == prevActive) {
                        bg.setColor((int) argb.evaluate(t, dotColorActive, dotColorInactive));
                    }
                }
            }
        });
        dotAnimator.start();
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresh unread count each time Home is shown so the bell dot reflects
        // notifications that were read on the notification screen.
        if (notificationViewModel != null) {
            notificationViewModel.load();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (dotAnimator != null) {
            dotAnimator.cancel();
            dotAnimator = null;
        }
        sliderDots.clear();
        binding = null;
    }
}
