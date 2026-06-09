package com.example.app.Fragment.Dialog;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.example.app.Domain.Model.SearchFilter;
import com.example.app.R;
import com.example.app.databinding.BottomSheetFilterBinding;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.Arrays;
import java.util.List;

public class FilterBottomSheetFragment extends BottomSheetDialogFragment {

    public interface OnFilterApplied {
        void onApply(SearchFilter filter);
    }

    private static final String[] COLOR_HEX  = {"#1A1A1A", "#C9A8F0", "#A8D8F0", "#F0D87A", "#F4A8C0"};
    private static final String[] COLOR_NAMES = {"Black", "Purple", "Blue", "Yellow", "Pink"};
    private static final String[] LOCATIONS   = {"Hồ Chí Minh", "Hà Nội", "Đà Nẵng"};

    private BottomSheetFilterBinding binding;
    private OnFilterApplied callback;

    private int    selectedColorIndex = 0;
    private String selectedLocation   = LOCATIONS[0];

    private List<ImageView> colorViews;
    private List<ImageView> checkViews;
    private List<TextView>  locationBtns;

    public static FilterBottomSheetFragment newInstance(SearchFilter current) {
        return new FilterBottomSheetFragment();
    }

    public void setCallback(OnFilterApplied callback) {
        this.callback = callback;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        BottomSheetBehavior<FrameLayout> behavior = dialog.getBehavior();
        behavior.setFitToContents(true);
        behavior.setSkipCollapsed(true);
        dialog.setOnShowListener(d -> {
            if (dialog.getWindow() != null) {
                WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(
                        dialog.getWindow(), dialog.getWindow().getDecorView());
                controller.hide(WindowInsetsCompat.Type.navigationBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        });
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetFilterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupSlider();
        setupColorPicker();
        setupLocationChips();

        binding.btnApplyFilter.setOnClickListener(v -> {
            SearchFilter filter = new SearchFilter();
            List<Float> vals = binding.sliderPrice.getValues();
            filter.minPrice = vals.get(0);
            filter.maxPrice = vals.get(1);
            filter.colorHex = COLOR_HEX[selectedColorIndex];
            filter.location = selectedLocation;
            if (callback != null) callback.onApply(filter);
            dismiss();
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        BottomSheetDialog dialog = (BottomSheetDialog) getDialog();
        if (dialog != null) {
            // Remove forced STATE_EXPANDED to allow wrap_content height
        }
    }

    private void setupSlider() {
        int sizePx = (int) (12 * getResources().getDisplayMetrics().density);
        binding.sliderPrice.setThumbWidth(sizePx);
        binding.sliderPrice.setThumbHeight(sizePx);
        binding.sliderPrice.setCustomThumbDrawable(R.drawable.thumb_slider);
        binding.sliderPrice.setValues(0f, 80f);
        binding.sliderPrice.addOnChangeListener((slider, value, fromUser) -> {
            List<Float> vals = slider.getValues();
            binding.tvPriceRange.setText(com.example.app.Util.PriceUtils.format(vals.get(0).floatValue())
                    + " - " + com.example.app.Util.PriceUtils.format(vals.get(1).floatValue()));
        });
    }

    private void setupColorPicker() {
        colorViews = Arrays.asList(
                binding.ivColor1, binding.ivColor2, binding.ivColor3,
                binding.ivColor4, binding.ivColor5);
        checkViews = Arrays.asList(
                binding.ivCheck1, binding.ivCheck2, binding.ivCheck3,
                binding.ivCheck4, binding.ivCheck5);

        // Draw each color circle
        for (int i = 0; i < colorViews.size(); i++) {
            drawCircle(colorViews.get(i), COLOR_HEX[i]);
            int idx = i;
            // Click handled on the FrameLayout parent
            colorViews.get(i).getParent().getParent(); // no-op — wire via FrameLayout ids below
        }

        // Wire clicks on the FrameLayout containers
        List<View> frames = Arrays.asList(
                binding.frameColor1, binding.frameColor2, binding.frameColor3,
                binding.frameColor4, binding.frameColor5);
        for (int i = 0; i < frames.size(); i++) {
            int idx = i;
            frames.get(i).setOnClickListener(v -> selectColor(idx));
        }

        selectColor(0); // black selected by default
    }

    private void selectColor(int index) {
        selectedColorIndex = index;
        for (int i = 0; i < checkViews.size(); i++) {
            checkViews.get(i).setVisibility(i == index ? View.VISIBLE : View.GONE);
        }
        binding.tvSelectedColor.setText(COLOR_NAMES[index]);
    }

    private void drawCircle(ImageView iv, String hex) {
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(Color.parseColor(hex));
        iv.setImageDrawable(circle);
    }

    private void setupLocationChips() {
        locationBtns = Arrays.asList(
                binding.btnLoc1, binding.btnLoc2, binding.btnLoc3);

        for (int i = 0; i < locationBtns.size(); i++) {
            int idx = i;
            locationBtns.get(i).setOnClickListener(v -> selectLocation(idx));
        }
        selectLocation(0); // San Diego selected by default
    }

    private void selectLocation(int index) {
        selectedLocation = LOCATIONS[index];
        for (int i = 0; i < locationBtns.size(); i++) {
            if (i == index) {
                locationBtns.get(i).setBackgroundResource(R.drawable.bg_location_chip_selected);
                locationBtns.get(i).setTextColor(Color.WHITE);
            } else {
                locationBtns.get(i).setBackgroundResource(R.drawable.bg_location_chip_unselected);
                locationBtns.get(i).setTextColor(Color.parseColor("#1A1A1A"));
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
