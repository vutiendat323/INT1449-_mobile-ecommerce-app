package com.example.app.Fragment.Shop;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.app.R;
import com.example.app.UI.Activity.ShopActivity;

public class ProfileTabFragment extends Fragment {

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tab_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        NavHostFragment navHostFragment = (NavHostFragment)
                getChildFragmentManager().findFragmentById(R.id.nav_host_profile);
        if (navHostFragment != null) {
            navHostFragment.getNavController().addOnDestinationChangedListener(
                    (ctrl, dest, args) -> notifyActivity(dest.getId() == R.id.profileFragment));
        }
    }

    private void notifyActivity(boolean atRoot) {
        if (isAdded() && requireActivity() instanceof ShopActivity) {
            ((ShopActivity) requireActivity()).setNavbarVisible(atRoot);
        }
    }
}
