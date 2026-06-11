package com.example.app.UI.Activity;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.badge.BadgeDrawable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;
import androidx.viewpager2.widget.ViewPager2;

import com.example.app.Adapter.ShopPagerAdapter;
import com.example.app.Data.Remote.Api.APIClient;
import com.example.app.R;
import com.example.app.Util.LocaleHelper;
import com.example.app.Util.NetworkResult;
import com.example.app.Util.TokenManager;
import com.example.app.ViewModel.CartViewModel;
import com.example.app.ViewModel.FavoriteViewModel;
import com.example.app.databinding.ActivityShopBinding;

public class ShopActivity extends AppCompatActivity {

    private ActivityShopBinding binding;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }
    private CartViewModel cartViewModel;
    private static final String TAG = "ShopActivity";

    private static final int[] TAB_MENU_IDS = {
            R.id.homeFragment, R.id.searchFragment, R.id.savedFragment, R.id.cartFragment, R.id.profileFragment
    };
    private static final int[] NAV_HOST_IDS = {
            R.id.nav_host_home, R.id.nav_host_search, R.id.nav_host_saved, R.id.nav_host_cart, R.id.nav_host_profile
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Rehydrate the API token on cold start. After login this Activity becomes
        // the task root (CLEAR_TASK), so if the process is killed (low memory / crash)
        // the OS can relaunch ShopActivity directly — without this, the static auth
        // token is null and every screen loads unauthenticated (blank "Hi, User").
        APIClient.init(this);
        String token = TokenManager.getToken(this);
        if (token == null || token.isEmpty()) {
            // No session left → go back to the login flow.
            Intent intent = new Intent(this, AuthActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }
        APIClient.setToken(token);

        binding = ActivityShopBinding.inflate(LayoutInflater.from(this));
        setContentView(binding.getRoot());

        cartViewModel = new ViewModelProvider(this).get(CartViewModel.class);

        FavoriteViewModel favoriteViewModel = new ViewModelProvider(this).get(FavoriteViewModel.class);
        favoriteViewModel.loadFavorites();

        setupViewPager();
        setupBottomNav();
        setupBackHandler();
        observeCartProductsCount();
        cartViewModel.getCartItemCount();
    }

    private void setupViewPager() {
        binding.viewPager.setAdapter(new ShopPagerAdapter(this));
        binding.viewPager.setOffscreenPageLimit(3);
        binding.viewPager.setUserInputEnabled(true);

        binding.viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                binding.cnbBottomMenu.setSelectedItemId(TAB_MENU_IDS[position]);
                // Keep the cart badge in sync after add/remove operations on other tabs
                cartViewModel.getCartItemCount();
                // Show navbar on page change; destination listener will hide if needed
                binding.cnbBottomMenu.setVisibility(View.VISIBLE);
                // Then re-check: if the tab we just revealed is deep, hide it
                updateNavbarVisibilityFromTab(position);
            }
        });
    }

    private void setupBottomNav() {
        binding.cnbBottomMenu.setSelectedItemId(TAB_MENU_IDS[0]);
        binding.cnbBottomMenu.setOnItemSelectedListener(item -> {
            int position = menuIdToPosition(item.getItemId());
            if (position >= 0) {
                binding.viewPager.setCurrentItem(position, true);
            }
            return true;
        });
    }

    private void setupBackHandler() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                NavHostFragment navHost = getActiveNavHost();
                if (navHost != null && navHost.getNavController().popBackStack()) {
                    return;
                }
                int current = binding.viewPager.getCurrentItem();
                if (current != 0) {
                    binding.viewPager.setCurrentItem(0, true);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    public void setNavbarVisible(boolean visible) {
        int page = binding.viewPager.getCurrentItem();
        NavHostFragment navHost = getActiveNavHost();
        if (navHost == null) {
            binding.cnbBottomMenu.setVisibility(View.VISIBLE);
            return;
        }
        // Only apply the visibility change if this notification is from the active tab
        int destId = navHost.getNavController().getCurrentDestination() != null
                ? navHost.getNavController().getCurrentDestination().getId() : 0;
        boolean isAtTabRoot = destId == TAB_MENU_IDS[page];
        binding.cnbBottomMenu.setVisibility(isAtTabRoot ? View.VISIBLE : View.GONE);
    }

    public void navigateToCartTab() {
        binding.viewPager.setCurrentItem(3, true);
    }

    /** Re-fetch the cart item count so the Cart tab badge stays in sync. */
    public void refreshCartCount() {
        cartViewModel.getCartItemCount();
    }

    public void navigateToProfileTab() {
        binding.viewPager.setCurrentItem(4, true);
    }

    /**
     * Enable/disable horizontal swiping between bottom-nav tabs. Screens that own a
     * horizontal pager (e.g. the Product Detail image gallery) disable it so their
     * swipes page through their own content instead of leaking to tab switching.
     */
    public void setTabSwipeEnabled(boolean enabled) {
        if (binding != null) {
            binding.viewPager.setUserInputEnabled(enabled);
        }
    }

    public void navigateToSearchTab() {
        binding.viewPager.setCurrentItem(1, true);
    }

    /** Notification "Browse now" → return to the Home feed. */
    public void navigateToHomeTab() {
        binding.viewPager.setCurrentItem(0, true);
    }

    /**
     * Notification "Track order" → switch to the Profile tab and open the Orders
     * list. The Profile nav host may not be attached right after the tab swap, so
     * we retry until it is (mirrors {@link #tryBrowseLatest(int)}).
     */
    public void openOrders() {
        binding.viewPager.setCurrentItem(4, true);
        tryOpenOrders(0);
    }

    private void tryOpenOrders(int attempt) {
        if (binding == null || attempt > 20) return;
        NavHostFragment navHost = getNavHostAt(4);
        if (navHost != null && navHost.getView() != null) {
            NavController nc = navHost.getNavController();
            NavDestination dest = nc.getCurrentDestination();
            if (dest != null && dest.getId() == R.id.ordersFragment) {
                return; // already showing orders
            }
            if (dest != null && dest.getId() == R.id.profileFragment) {
                nc.navigate(R.id.action_profileFragment_to_ordersFragment);
                return;
            }
        }
        binding.viewPager.postDelayed(() -> tryOpenOrders(attempt + 1), 50);
    }

    /** Home "See All" → switch to Search tab and browse all latest products. */
    public void openNewArrivals() {
        binding.viewPager.setCurrentItem(1, true);
        tryBrowseLatest(0);
    }

    private void tryBrowseLatest(int attempt) {
        if (binding == null || attempt > 20) return;
        NavHostFragment navHost = getNavHostAt(1);
        Fragment current = navHost != null
                ? navHost.getChildFragmentManager().getPrimaryNavigationFragment()
                : null;
        if (current instanceof com.example.app.Fragment.Shop.SearchFragment) {
            ((com.example.app.Fragment.Shop.SearchFragment) current).browseLatest();
        } else {
            // The Search tab fragment may not be attached yet right after the swap.
            binding.viewPager.postDelayed(() -> tryBrowseLatest(attempt + 1), 50);
        }
    }

    private void updateNavbarVisibilityFromTab(int position) {
        NavHostFragment navHost = getNavHostAt(position);
        if (navHost == null || navHost.getNavController().getCurrentDestination() == null) {
            binding.cnbBottomMenu.setVisibility(View.VISIBLE);
            return;
        }
        int destId = navHost.getNavController().getCurrentDestination().getId();
        boolean atRoot = destId == TAB_MENU_IDS[position];
        binding.cnbBottomMenu.setVisibility(atRoot ? View.VISIBLE : View.GONE);
    }

    private NavHostFragment getActiveNavHost() {
        return getNavHostAt(binding.viewPager.getCurrentItem());
    }

    private NavHostFragment getNavHostAt(int position) {
        String tag = "f" + position;
        Fragment tabFragment = getSupportFragmentManager().findFragmentByTag(tag);
        if (tabFragment == null || tabFragment.getView() == null) return null;
        return (NavHostFragment) tabFragment.getChildFragmentManager()
                .findFragmentById(NAV_HOST_IDS[position]);
    }

    private int menuIdToPosition(int menuId) {
        for (int i = 0; i < TAB_MENU_IDS.length; i++) {
            if (TAB_MENU_IDS[i] == menuId) return i;
        }
        return -1;
    }

    private void observeCartProductsCount() {
        cartViewModel.getCount().observe(this, networkResult -> {
            if (networkResult instanceof NetworkResult.Loading) {
                Log.d(TAG, "Cart count loading...");
            } else if (networkResult instanceof NetworkResult.Success) {
                Integer data = networkResult.getData();
                int count = data != null ? data : 0;
                Log.d(TAG, "Cart count: " + count);
                updateCartBadge(count);
            } else if (networkResult instanceof NetworkResult.Error) {
                Log.e(TAG, "Error fetching cart count: " + networkResult.getMessage());
                Toast.makeText(this, "Oops error occurred while fetching cart count", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** Show a small primary-coloured dot on the Cart tab whenever the cart has items. */
    private void updateCartBadge(int count) {
        if (count > 0) {
            BadgeDrawable badge = binding.cnbBottomMenu.getOrCreateBadge(R.id.cartFragment);
            badge.setBackgroundColor(ContextCompat.getColor(this, R.color.kutuku_primary));
            badge.setVisible(true);
        } else {
            binding.cnbBottomMenu.removeBadge(R.id.cartFragment);
        }
    }
}
