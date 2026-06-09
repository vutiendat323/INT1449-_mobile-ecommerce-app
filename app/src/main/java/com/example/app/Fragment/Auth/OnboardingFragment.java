package com.example.app.Fragment.Auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.viewpager2.widget.ViewPager2;

import com.example.app.Adapter.OnboardingAdapter;
import com.example.app.R;
import com.example.app.databinding.FragmentOnboardingBinding;

public class OnboardingFragment extends Fragment {
    private FragmentOnboardingBinding binding;
    private ImageView[] dots;
    private String[] titles;
    private String[] descriptions;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentOnboardingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Fashion / e-commerce imagery matching each slide's theme.
        String[] images = {
                // "Various Collections Of The Latest Products" — clothing rack / store
                "https://images.pexels.com/photos/1884581/pexels-photo-1884581.jpeg?auto=compress&cs=tinysrgb&w=800",
                // "Complete Collection Of Colors And Sizes" — colorful apparel
                "https://images.pexels.com/photos/996329/pexels-photo-996329.jpeg?auto=compress&cs=tinysrgb&w=800",
                // "Find The Most Suitable Outfit For You" — styled outfit
                "https://images.pexels.com/photos/2065200/pexels-photo-2065200.jpeg?auto=compress&cs=tinysrgb&w=800"
        };
        titles = new String[]{
                getString(R.string.onboarding_title_1),
                getString(R.string.onboarding_title_2),
                getString(R.string.onboarding_title_3)
        };
        descriptions = new String[]{
                getString(R.string.onboarding_desc),
                getString(R.string.onboarding_desc),
                getString(R.string.onboarding_desc)
        };

        OnboardingAdapter adapter = new OnboardingAdapter(images);
        binding.viewPager.setAdapter(adapter);

        dots = new ImageView[]{binding.dot0, binding.dot1, binding.dot2};

        // Set initial title/description for page 0
        updateContent(0);

        binding.viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateDots(position);
                updateContent(position);
            }
        });

        binding.btnCreateAccount.setOnClickListener(v ->
                Navigation.findNavController(v)
                        .navigate(R.id.action_onboardingFragment_to_registerFragment));

        binding.tvAlreadyHaveAccount.setOnClickListener(v ->
                Navigation.findNavController(v)
                        .navigate(R.id.action_onboardingFragment_to_loginFragment));
    }

    private void updateContent(int position) {
        binding.tvTitle.setText(titles[position]);
        binding.tvDescription.setText(descriptions[position]);
    }

    private void updateDots(int selected) {
        for (int i = 0; i < dots.length; i++) {
            dots[i].setImageResource(i == selected ? R.drawable.dot_active : R.drawable.dot_inactive);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
