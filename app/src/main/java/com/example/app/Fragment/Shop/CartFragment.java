package com.example.app.Fragment.Shop;

import android.text.SpannableString;
import android.text.Spannable;
import android.text.style.RelativeSizeSpan;
import android.text.style.SuperscriptSpan;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.bottomsheet.BottomSheetBehavior;

import com.example.app.Adapter.CartAdapter;
import com.example.app.R;
import com.example.app.Domain.Model.Cart;
import com.example.app.Util.NetworkResult;
import com.example.app.ViewModel.CartViewModel;
import com.example.app.databinding.FragmentCartBinding;

import java.util.List;

public class CartFragment extends Fragment implements CartAdapter.CartAdapterListener {

    private FragmentCartBinding binding;
    private CartViewModel cartViewModel;
    private CartAdapter cartAdapter;
    private Double totalPrice = 0.0;
    private BottomSheetBehavior<View> sheetBehavior;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentCartBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        cartViewModel = new ViewModelProvider(this).get(CartViewModel.class);
        cartAdapter = new CartAdapter(this);

        binding.rvCart.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvCart.setAdapter(cartAdapter);

        setupBottomSheet();
        observeViewModel();
        setupClickListeners();
    }

    private void observeViewModel() {
        cartViewModel.cartItems.observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                List<Cart> data = ((NetworkResult.Success<List<Cart>>) result).getData();
                List<Cart> items = data != null ? data : java.util.Collections.emptyList();
                cartAdapter.updateList(items);
                boolean isEmpty = items.isEmpty();
                binding.emptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
                binding.rvCart.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
                binding.btnCheckout.setEnabled(!isEmpty);
                binding.btnCheckout.setAlpha(isEmpty ? 0.5f : 1f);
            } else if (result instanceof NetworkResult.Error) {
                Toast.makeText(requireContext(),
                        ((NetworkResult.Error<?>) result).getMessage(), Toast.LENGTH_SHORT).show();
            }
        });

        cartViewModel.cartActionStatus.observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                // Reload from server to stay in sync (quantity / delete confirmed)
                cartViewModel.loadCartItems();
            } else if (result instanceof NetworkResult.Error) {
                // Rollback: reload from server to restore true state
                cartViewModel.loadCartItems();
                Toast.makeText(requireContext(),
                        ((NetworkResult.Error<?>) result).getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });

        cartViewModel.getSubtotal().observe(getViewLifecycleOwner(), v ->
                binding.tvSubtotal.setText(formatPrice(v)));

        cartViewModel.getDeliveryFee().observe(getViewLifecycleOwner(), v ->
                binding.tvShipping.setText(formatPrice(v)));

        cartViewModel.getTotalAmount().observe(getViewLifecycleOwner(), v -> {
            totalPrice = v;
            binding.tvTotal.setText(formatPrice(v));
        });
    }

    private void setupBottomSheet() {
        sheetBehavior = BottomSheetBehavior.from(binding.bottomSheetCart);
        sheetBehavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override
            public void onStateChanged(@NonNull View sheet, int newState) {
                if (newState == BottomSheetBehavior.STATE_EXPANDED) {
                    binding.scrim.setVisibility(View.VISIBLE);
                } else if (newState == BottomSheetBehavior.STATE_COLLAPSED) {
                    binding.scrim.setVisibility(View.INVISIBLE);
                    binding.scrim.setAlpha(0f);
                }
            }

            @Override
            public void onSlide(@NonNull View sheet, float slideOffset) {
                float alpha = Math.max(0f, slideOffset) * 0.5f;
                binding.scrim.setVisibility(View.VISIBLE);
                binding.scrim.setAlpha(alpha);
            }
        });

        // Tapping scrim collapses the sheet
        binding.scrim.setOnClickListener(v ->
                sheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED));
    }

    private void setupClickListeners() {
        // Cart icon expands the summary sheet
        binding.ivCartIcon.setOnClickListener(v ->
                sheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED));

        binding.btnCheckout.setOnClickListener(v -> {
            List<Cart> items = null;
            if (cartViewModel.cartItems.getValue() instanceof NetworkResult.Success) {
                items = ((NetworkResult.Success<List<Cart>>) cartViewModel.cartItems.getValue()).getData();
            }
            if (items != null && !items.isEmpty() && totalPrice != null) {
                Cart[] arr = items.toArray(new Cart[0]);
                CartFragmentDirections.ActionCartFragmentToPaymentFragment action =
                        CartFragmentDirections.actionCartFragmentToPaymentFragment(
                                totalPrice.floatValue(), arr);
                NavHostFragment.findNavController(this).navigate(action);
            } else if (items != null && items.isEmpty()) {
                Toast.makeText(requireContext(), getString(R.string.toast_cart_empty), Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), getString(R.string.toast_cart_details_error), Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** Formats a price value with a small superscript dollar sign. */
    private SpannableString formatPrice(double price) {
        return com.example.app.Util.PriceUtils.formatSpannable(price);
    }

    @Override
    public void onQuantityIncrease(Cart cartItem, int position) {
        cartViewModel.incrementCartItemQuantity(cartItem.getId(), cartItem.getQuantity());
    }

    @Override
    public void onQuantityDecrease(Cart cartItem, int position) {
        if (cartItem.getQuantity() > 1) {
            cartViewModel.decrementCartItemQuantity(cartItem.getId(), cartItem.getQuantity());
        } else {
            cartViewModel.removeCartItem(cartItem.getId());
        }
    }

    @Override
    public void onDeleteItem(Cart cartItem, int position) {
        // Pessimistic: call API first, let cartActionStatus.Success reload the list.
        // Do NOT remove from adapter immediately — avoids ghost state if API fails.
        cartViewModel.removeCartItem(cartItem.getId());
    }

    @Override
    public void onItemClick(Cart cartItem) {
        CartFragmentDirections.ActionCartFragmentToProductDetailFragment action =
                CartFragmentDirections.actionCartFragmentToProductDetailFragment(cartItem.getProduct());
        NavHostFragment.findNavController(this).navigate(action);
    }

    @Override
    public void onResume() {
        super.onResume();
        cartViewModel.loadCartItems();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
