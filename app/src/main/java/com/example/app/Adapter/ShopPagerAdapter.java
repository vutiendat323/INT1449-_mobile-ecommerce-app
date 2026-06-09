package com.example.app.Adapter;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.app.Fragment.Shop.CartTabFragment;
import com.example.app.Fragment.Shop.HomeTabFragment;
import com.example.app.Fragment.Shop.ProfileTabFragment;
import com.example.app.Fragment.Shop.SavedTabFragment;
import com.example.app.Fragment.Shop.SearchTabFragment;

public class ShopPagerAdapter extends FragmentStateAdapter {

    public ShopPagerAdapter(@NonNull FragmentActivity activity) {
        super(activity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 1: return new SearchTabFragment();
            case 2: return new SavedTabFragment();
            case 3: return new CartTabFragment();
            case 4: return new ProfileTabFragment();
            default: return new HomeTabFragment();
        }
    }

    @Override
    public int getItemCount() {
        return 5;
    }
}
