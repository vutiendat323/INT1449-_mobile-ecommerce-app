package com.example.app.Fragment.Account;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.app.Adapter.BillingAdapter;
import com.example.app.Domain.Model.Order;
import com.example.app.Util.NetworkResult;
import com.example.app.Util.PriceUtils;
import com.example.app.ViewModel.OrderViewModel;
import com.example.app.databinding.FragmentOrderDetailBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.shuhart.stepview.StepView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class OrderDetailFragment extends Fragment {
    private FragmentOrderDetailBinding binding;
    private BillingAdapter billingAdapter;
    private OrderViewModel orderViewModel;
    private Order order;

    private static final String STATUS_ORDERED    = "Ordered";
    private static final String STATUS_CONFIRMED  = "Confirmed";
    private static final String STATUS_SHIPPED    = "Shipped";
    private static final String STATUS_DELIVERED  = "Delivered";
    private static final String STATUS_CANCELLED  = "Cancelled";

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentOrderDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        orderViewModel = new ViewModelProvider(this).get(OrderViewModel.class);

        if (getArguments() != null) {
            OrderDetailFragmentArgs args = OrderDetailFragmentArgs.fromBundle(requireArguments());
            order = args.getOrder();
        }

        bindOrderData();
        setupStepView();
        setupCancelButton();
        observeCancel();

        binding.ivCloseOrder.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
    }

    private void bindOrderData() {
        binding.tvOrderId.setText("Order #" + order.getOrderId());
        if (order.getAddress() != null) {
            binding.tvFullName.setText(order.getAddress().getFullName());
            binding.tvAddress.setText(
                    order.getAddress().getStreet() + " " + order.getAddress().getCity());
            binding.tvPhoneNumber.setText(order.getAddress().getPhone());
        }
        binding.tvTotalPrice.setText(PriceUtils.format(order.getTotalPrice()));

        billingAdapter = new BillingAdapter();
        binding.rvProducts.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvProducts.setAdapter(billingAdapter);
        if (order.getProducts() != null) {
            billingAdapter.differ.submitList(order.getProducts());
        }
    }

    // Show cancel button only when the order can still be cancelled
    private void setupCancelButton() {
        String status = order.getOrderStatus();
        boolean cancellable = STATUS_ORDERED.equals(status) || STATUS_CONFIRMED.equals(status);
        binding.btnCancelOrder.setVisibility(cancellable ? View.VISIBLE : View.GONE);

        binding.btnCancelOrder.setOnClickListener(v -> showCancelConfirmation());
    }

    private void showCancelConfirmation() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Cancel Order")
                .setMessage("Are you sure you want to cancel this order? This action cannot be undone.")
                .setNegativeButton("Keep Order", (dialog, which) -> dialog.dismiss())
                .setPositiveButton("Yes, Cancel", (dialog, which) -> {
                    dialog.dismiss();
                    binding.btnCancelOrder.setEnabled(false);
                    binding.btnCancelOrder.setText("Cancelling…");
                    orderViewModel.cancelOrder(order.getOrderId());
                })
                .show();
    }

    private void observeCancel() {
        orderViewModel.getCancelData().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;

            if (result instanceof NetworkResult.Loading) {
                // Button already disabled in showCancelConfirmation
            } else if (result instanceof NetworkResult.Success) {
                Order cancelled = result.getData();
                if (cancelled != null) order = cancelled;

                // Update UI to reflect cancelled state
                binding.btnCancelOrder.setVisibility(View.GONE);
                setupStepView(); // re-render step view with new status if needed
                Toast.makeText(requireContext(),
                        "Order cancelled successfully.", Toast.LENGTH_SHORT).show();
                orderViewModel.resetCancelData();

                // Navigate back after short delay so user sees the toast
                binding.getRoot().postDelayed(() -> {
                    if (binding != null)
                        NavHostFragment.findNavController(this).navigateUp();
                }, 1200);

            } else if (result instanceof NetworkResult.Error) {
                binding.btnCancelOrder.setEnabled(true);
                binding.btnCancelOrder.setText("Cancel Order");
                Toast.makeText(requireContext(),
                        result.getMessage(), Toast.LENGTH_LONG).show();
                orderViewModel.resetCancelData();
            }
        });
    }

    private void setupStepView() {
        String status = order.getOrderStatus();

        // For cancelled orders, show a 1-step "Cancelled" view instead of the progress steps
        if (STATUS_CANCELLED.equals(status)) {
            binding.stepView.setSteps(new ArrayList<>(List.of("Cancelled")));
            binding.stepView.go(0, false);
            return;
        }

        List<String> steps = new ArrayList<>(Arrays.asList(
                STATUS_ORDERED, STATUS_CONFIRMED, STATUS_SHIPPED, STATUS_DELIVERED));
        binding.stepView.setSteps(steps);

        int currentStep = 0;
        if (STATUS_CONFIRMED.equals(status))  currentStep = 1;
        else if (STATUS_SHIPPED.equals(status))   currentStep = 2;
        else if (STATUS_DELIVERED.equals(status)) currentStep = 3;

        binding.stepView.go(currentStep, false);
        if (currentStep == 3) binding.stepView.done(true);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
