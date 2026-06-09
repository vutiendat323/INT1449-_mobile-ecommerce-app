package com.example.app.Fragment.Account;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.app.Adapter.OrdersAdapter;
import com.example.app.Domain.Model.Cart;
import com.example.app.Domain.Model.Order;
import com.example.app.Domain.Model.Status;
import com.example.app.R;
import com.example.app.UI.Activity.ShopActivity;
import com.example.app.Util.NetworkResult;
import com.example.app.ViewModel.OrderViewModel;
import com.example.app.databinding.FragmentOrdersBinding;

import java.util.ArrayList;
import java.util.List;

public class OrdersFragment extends Fragment {

    private FragmentOrdersBinding binding;
    private OrderViewModel viewModel;
    private OrdersAdapter activeAdapter;
    private OrdersAdapter historyAdapter;
    private boolean isMyOrderTabSelected = true;
    private List<Order> activeOrders = new ArrayList<>();
    private List<Order> historyOrders = new ArrayList<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentOrdersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(OrderViewModel.class);

        setupAdapters();
        setupTabs();
        setupClickListeners();
        observeViewModel();
        viewModel.getListOfOrders();
    }

    private void setupAdapters() {
        activeAdapter = new OrdersAdapter();
        historyAdapter = new OrdersAdapter();

        binding.rvMyOrders.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvMyOrders.setAdapter(activeAdapter);
        binding.rvMyOrders.setOverScrollMode(View.OVER_SCROLL_NEVER);

        binding.rvHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvHistory.setAdapter(historyAdapter);
        binding.rvHistory.setOverScrollMode(View.OVER_SCROLL_NEVER);

        // My Order tab: card → tracking, Track Order button → tracking
        activeAdapter.setShowTrackButton(true);
        activeAdapter.setCardListener(order -> navigateToTracking(order));
        activeAdapter.setTrackListener(order -> navigateToTracking(order));

        // History tab: card → tracking, Leave Review for Delivered orders
        historyAdapter.setShowTrackButton(false);
        historyAdapter.setCardListener(order -> navigateToTracking(order));
        historyAdapter.setReviewListener(order -> {
            long productId = 0;
            java.util.List<Cart> products = order.getProducts();
            if (products != null && !products.isEmpty() && products.get(0).getProduct() != null) {
                productId = products.get(0).getProduct().getId();
            }
            LeaveReviewBottomSheet sheet = LeaveReviewBottomSheet.newInstance(order.getOrderId(), productId);
            sheet.setSubmitListener((orderId, rating) ->
                    historyAdapter.markReviewed(orderId, rating));
            sheet.show(getChildFragmentManager(), LeaveReviewBottomSheet.class.getSimpleName());
        });
    }

    private void setupTabs() {
        selectTab(true);
    }

    private void setupClickListeners() {
        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack());

        // Toolbar cart icon → jump to the Cart tab
        binding.ivCart.setOnClickListener(v -> {
            if (requireActivity() instanceof ShopActivity) {
                ((ShopActivity) requireActivity()).navigateToCartTab();
            }
        });

        binding.tabMyOrder.setOnClickListener(v -> {
            if (!isMyOrderTabSelected) selectTab(true);
        });
        binding.tabHistory.setOnClickListener(v -> {
            if (isMyOrderTabSelected) selectTab(false);
        });
    }

    private void selectTab(boolean myOrder) {
        isMyOrderTabSelected = myOrder;

        // Toggle RecyclerViews
        binding.rvMyOrders.setVisibility(myOrder ? View.VISIBLE : View.GONE);
        binding.rvHistory.setVisibility(myOrder ? View.GONE : View.VISIBLE);

        // Active tab: white pill background; inactive: transparent
        binding.tabMyOrder.setBackground(myOrder
                ? ContextCompat.getDrawable(requireContext(), R.drawable.bg_tab_segment_active)
                : null);
        binding.tabHistory.setBackground(myOrder
                ? null
                : ContextCompat.getDrawable(requireContext(), R.drawable.bg_tab_segment_active));

        // Tab text style
        binding.tvTabMyOrder.setTextColor(myOrder ? 0xFF1A1A1A : 0xFF8A8A8A);
        binding.tvTabMyOrder.setTypeface(null, myOrder ? Typeface.BOLD : Typeface.NORMAL);

        binding.tvTabHistory.setTextColor(myOrder ? 0xFF8A8A8A : 0xFF1A1A1A);
        binding.tvTabHistory.setTypeface(null, myOrder ? Typeface.NORMAL : Typeface.BOLD);

        updateEmptyState();
    }

    private void observeViewModel() {
        viewModel.getListOfOrderData().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;

            if (result instanceof NetworkResult.Loading) {
                binding.pbOrders.setVisibility(View.VISIBLE);
                binding.emptyState.setVisibility(View.GONE);

            } else if (result instanceof NetworkResult.Success) {
                binding.pbOrders.setVisibility(View.GONE);
                distributeOrders(result.getData());

            } else if (result instanceof NetworkResult.Error) {
                binding.pbOrders.setVisibility(View.GONE);
                Toast.makeText(requireContext(),
                        "Error: " + result.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void distributeOrders(List<Order> all) {
        activeOrders = new ArrayList<>();
        historyOrders = new ArrayList<>();

        if (all != null) {
            for (Order o : all) {
                if (isActiveStatus(o.getOrderStatus())) activeOrders.add(o);
                else historyOrders.add(o);
            }
        }

        activeAdapter.setItems(activeOrders);
        historyAdapter.setItems(historyOrders);
        updateEmptyState();
    }

    private void updateEmptyState() {
        List<Order> current = isMyOrderTabSelected ? activeOrders : historyOrders;
        boolean isEmpty = current.isEmpty() && binding.pbOrders.getVisibility() != View.VISIBLE;
        binding.emptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        if (isMyOrderTabSelected) {
            binding.tvEmptyTitle.setText(R.string.orders_no_ongoing);
            binding.tvEmptyMessage.setText(R.string.orders_no_ongoing_sub);
        } else {
            binding.tvEmptyTitle.setText(R.string.orders_no_completed);
            binding.tvEmptyMessage.setText(R.string.orders_no_completed_sub);
        }
    }

    private void navigateToTracking(Order order) {
        OrdersFragmentDirections.ActionOrdersFragmentToOrderTrackingFragment action =
                OrdersFragmentDirections.actionOrdersFragmentToOrderTrackingFragment(order);
        NavHostFragment.findNavController(this).navigate(action);
    }

    private static boolean isActiveStatus(String status) {
        return Status.Ordered.toString().equals(status)
                || Status.Confirmed.toString().equals(status)
                || Status.Shipped.toString().equals(status);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
