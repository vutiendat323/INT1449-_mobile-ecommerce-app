package com.example.app.Fragment.Shop;

import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.app.Adapter.ProductImagePagerAdapter;

import com.bumptech.glide.Glide;
import com.example.app.Adapter.ColorAdapter;
import com.example.app.UI.Activity.ShopActivity;
import com.example.app.Adapter.PicturesAdapter;
import com.example.app.Adapter.SizeAdapter;
import com.example.app.Domain.Model.Product;
import com.example.app.R;
import com.example.app.Util.NetworkResult;
import com.example.app.ViewModel.ProductDetailViewModel;
import com.example.app.ViewModel.ReviewViewModel;
import com.example.app.Data.Remote.Model.ProductReviewsPageResponse;
import com.example.app.databinding.FragmentDetailBinding;

import java.util.Locale;

import java.util.ArrayList;
import java.util.List;

public class ProductDetailFragment extends Fragment {
    private FragmentDetailBinding binding;
    private ProductDetailViewModel viewModel;
    private ReviewViewModel reviewViewModel;
    private Product product;
    private String selectedColor = null;
    private String selectedSize = null;
    private int quantity = 1;
    private boolean isDescriptionExpanded = false;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ProductDetailViewModel.class);
        reviewViewModel = new ViewModelProvider(this).get(ReviewViewModel.class);


        if (getArguments() != null) {
            ProductDetailFragmentArgs args = ProductDetailFragmentArgs.fromBundle(requireArguments());
            product = args.getProduct();
        }

        if (product == null) return;

        binding.tvTitle.setText(product.getTitle());
        binding.tvPrice.setText(com.example.app.Util.PriceUtils.formatSpannable(product.getPrice()));
        binding.tvOldPrice.setText(com.example.app.Util.PriceUtils.format(product.getOldPrice())); // stub, not shown
        binding.tvDescription.setText(product.getDescription());
        // Rating + review count are filled from the real reviews aggregate (see below);
        // show neutral placeholders meanwhile instead of the seeded product values.
        binding.tvProductRating.setText("0");
        binding.tvReviewCount.setText("(0 Review)");
        binding.tvReviewCount.setOnClickListener(v -> {
            android.os.Bundle args = new android.os.Bundle();
            args.putLong("productId", product.getId());
            NavHostFragment.findNavController(this).navigate(
                    R.id.action_productDetailFragment_to_reviewsFragment, args);
        });

        // Stepper: single touch listener on the pill container.
        // The "−" and "+" TextViews are pure labels with no interaction,
        // so M3 never injects any hover/ripple/state overlay on them.
        binding.tvQuantity.setText("1");
        binding.llStepper.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP) {
                float x = event.getX();
                float w = v.getWidth();
                if (x < w / 3f) {
                    if (quantity > 1) { quantity--; binding.tvQuantity.setText(String.valueOf(quantity)); }
                } else if (x > w * 2f / 3f) {
                    quantity++; binding.tvQuantity.setText(String.valueOf(quantity));
                }
            }
            return true;
        });

        // Read More / Read Less toggle
        binding.tvReadMore.setOnClickListener(v -> {
            if (isDescriptionExpanded) {
                binding.tvDescription.setMaxLines(3);
                binding.tvDescription.setEllipsize(android.text.TextUtils.TruncateAt.END);
                binding.tvReadMore.setText(R.string.detail_read_more);
                isDescriptionExpanded = false;
            } else {
                binding.tvDescription.setMaxLines(Integer.MAX_VALUE);
                binding.tvDescription.setEllipsize(null);
                binding.tvReadMore.setText(R.string.detail_read_less);
                isDescriptionExpanded = true;
            }
        });

        initSize();
        initPicList();
        initColor();

        viewModel.loadProductDetail(product.getId());
        viewModel.getProductDetailData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                Product detail = ((NetworkResult.Success<Product>) result).getData();
                if (detail != null) {
                    refreshSizeColor(detail.getSize(), detail.getColor());
                    if (!detail.getPicUrl().isEmpty()) {
                        setupImageGallery(detail.getPicUrl());
                    }
                    // Description is only available from the detail endpoint, not the list
                    if (detail.getDescription() != null && !detail.getDescription().isEmpty()) {
                        binding.tvDescription.setText(detail.getDescription());
                    }
                    // NOTE: rating + review count are driven by the real reviews
                    // aggregate below (reviewViewModel), not the product row, so the
                    // header stays consistent with the Reviews screen.
                }
            }
        });

        // Real review aggregate (same source as the Reviews screen) → header rating + count
        reviewViewModel.getProductReviews().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                ProductReviewsPageResponse data =
                        ((NetworkResult.Success<ProductReviewsPageResponse>) result).getData();
                if (data != null && data.getStats() != null) {
                    double avg = data.getStats().getAvgRating();
                    int total = data.getStats().getTotal();
                    String score = avg == Math.floor(avg)
                            ? String.valueOf((int) avg)
                            : String.format(Locale.US, "%.1f", avg);
                    binding.tvProductRating.setText(score);
                    binding.tvReviewCount.setText("(" + total + " Review)");
                }
            }
        });
        reviewViewModel.loadProductReviews(product.getId(), "relevant");

        binding.ivBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());

        // Cart icon — jump to cart tab from any nav graph
        binding.ivShare.setOnClickListener(v ->
                ((ShopActivity) requireActivity()).navigateToCartTab());

        binding.btnAddToCart.setOnClickListener(v -> {
            if (selectedColor == null) {
                Toast.makeText(getContext(), getString(R.string.toast_select_color), Toast.LENGTH_SHORT).show();
                return;
            }
            viewModel.addToCart(product.getId(), quantity, selectedColor,
                    selectedSize != null ? selectedSize : "");
        });


        viewModel.getAddToCartStatus().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result instanceof NetworkResult.Loading) {
                loading(true);
            } else if (result instanceof NetworkResult.Success) {
                loading(false);
                Toast.makeText(getContext(), getString(R.string.toast_added_to_cart), Toast.LENGTH_SHORT).show();
                // Refresh the Cart tab badge so the new item shows immediately
                if (getActivity() instanceof ShopActivity) {
                    ((ShopActivity) requireActivity()).refreshCartCount();
                }
            } else if (result instanceof NetworkResult.Error) {
                loading(false);
                Toast.makeText(getContext(), "Error: " + result.getMessage(), Toast.LENGTH_LONG).show();
            }
        });


    }

    private void initSize() {
        // Set adapter for size selection
        binding.rvSizes.setAdapter(new SizeAdapter(product.getSize(), new SizeAdapter.OnSizeSelectedListener() {
            @Override
            public void onSizeClick(String size) {
                selectedSize = size;
            }
        }));
        binding.rvSizes.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
    }

    private void initPicList() {
        java.util.List<String> pics = product.getPicUrl();
        if (pics == null || pics.isEmpty()) return;
        setupImageGallery(pics);
    }

    private void setupImageGallery(java.util.List<String> pics) {
        ProductImagePagerAdapter adapter =
                new ProductImagePagerAdapter(pics, binding.vpProductImages);
        binding.vpProductImages.setAdapter(adapter);
        binding.vpProductImages.setOffscreenPageLimit(1);

        // Prevent ShopActivity's outer ViewPager2 from intercepting horizontal swipes.
        // Without this, every swipe on the image gallery switches the main tab (e.g. to Search).
        com.example.app.Util.ViewPager2TouchHelper.fixNestedScrolling(binding.vpProductImages);

        // Build dot indicators
        buildImageDots(pics.size(), 0);

        binding.vpProductImages.registerOnPageChangeCallback(
                new androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
                    @Override
                    public void onPageSelected(int position) {
                        buildImageDots(pics.size(), position);
                    }
                });
    }

    private void buildImageDots(int count, int active) {
        if (binding == null) return;
        binding.llImageDots.removeAllViews();
        if (count <= 1) return;

        float d = getResources().getDisplayMetrics().density;
        int activeW = (int) (18 * d);
        int inactiveW = (int) (7 * d);
        int h = (int) (7 * d);
        int margin = (int) (4 * d);

        for (int i = 0; i < count; i++) {
            View dot = new View(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    i == active ? activeW : inactiveW, h);
            lp.setMargins(margin, 0, margin, 0);
            dot.setLayoutParams(lp);
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.RECTANGLE);
            shape.setCornerRadius(50f);
            shape.setColor(i == active
                    ? android.graphics.Color.WHITE
                    : android.graphics.Color.parseColor("#80FFFFFF"));
            dot.setBackground(shape);
            binding.llImageDots.addView(dot);
        }
    }

    private void initColor() {
        List<String> colors = product.getColor();
        binding.rvColors.setAdapter(new ColorAdapter(new ArrayList<>(colors != null ? colors : new ArrayList<>()),
                new ColorAdapter.OnColorSelectedListener() {
            @Override
            public void onColorClick(String color) {
                selectedColor = color;
            }
        }));
        binding.rvColors.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        // Only show the ring/border container when there are colors to display
        binding.llColorContainer.setVisibility(
                colors == null || colors.isEmpty() ? View.GONE : View.VISIBLE);
    }


    private void refreshSizeColor(List<String> sizes, List<String> colors) {
        selectedSize = null;
        selectedColor = null;
        binding.rvSizes.setAdapter(new SizeAdapter(new ArrayList<>(sizes != null ? sizes : new ArrayList<>()),
                size -> selectedSize = size));
        binding.rvColors.setAdapter(new ColorAdapter(new ArrayList<>(colors != null ? colors : new ArrayList<>()),
                color -> selectedColor = color));
        // Only show the ring/border container when there are colors to display
        binding.llColorContainer.setVisibility(
                colors == null || colors.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void loading(boolean isLoading) {
        if (isLoading) {
            binding.btnAddToCart.setEnabled(false);
            binding.btnAddToCart.setText("");
            binding.btnAddToCart.setCompoundDrawables(null, null, null, null);
            binding.pbAddToCart.setVisibility(View.VISIBLE);
        } else {
            binding.btnAddToCart.setEnabled(true);
            binding.btnAddToCart.setText(R.string.detail_add_to_cart);
            binding.pbAddToCart.setVisibility(View.INVISIBLE);

            Drawable icon = ContextCompat.getDrawable(requireContext(), R.drawable.cart_icon);
            if (icon != null) {
                icon.setTint(getResources().getColor(R.color.white));
                binding.btnAddToCart.setCompoundDrawablesWithIntrinsicBounds(icon, null, null, null);
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // Disable bottom-tab swiping so horizontal swipes on the image gallery page
        // through the product photos instead of leaking through to tab switching.
        if (getActivity() instanceof ShopActivity) {
            ((ShopActivity) requireActivity()).setTabSwipeEnabled(false);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        // Restore tab swiping when leaving the detail screen.
        if (getActivity() instanceof ShopActivity) {
            ((ShopActivity) requireActivity()).setTabSwipeEnabled(true);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Release the ViewBinding to avoid leaking the destroyed view hierarchy and
        // to make the `binding == null` guards in posted/ViewPager2 callbacks effective.
        binding = null;
    }

}
