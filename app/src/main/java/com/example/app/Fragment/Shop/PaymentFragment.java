package com.example.app.Fragment.Shop;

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

import com.example.app.Adapter.PaymentProductAdapter;
import com.example.app.Domain.Model.Address;
import com.example.app.Domain.Model.Cart;
import com.example.app.Domain.Model.Order;
import com.example.app.Domain.Model.Status;
import com.example.app.R;
import com.example.app.Util.NetworkResult;
import com.example.app.ViewModel.AddressViewModel;
import com.example.app.ViewModel.OrderViewModel;
import com.example.app.ViewModel.PaymentViewModel;
import com.example.app.databinding.FragmentPaymentBinding;

import java.util.Arrays;
import java.util.List;

public class PaymentFragment extends Fragment {

    private FragmentPaymentBinding binding;
    private PaymentViewModel paymentViewModel;
    private OrderViewModel orderViewModel;
    private AddressViewModel addressViewModel;

    private float totalPrice = 0f;
    // Current selected payment method; defaults to COD (the only real option)
    private PaymentMethodBottomSheet.PaymentMethod selectedPaymentMethod =
            PaymentMethodBottomSheet.PaymentMethod.COD;
    private List<Cart> products;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentPaymentBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            PaymentFragmentArgs args = PaymentFragmentArgs.fromBundle(getArguments());
            totalPrice = args.getTotalPrice();
            Cart[] arr = args.getProducts();
            products = arr != null ? Arrays.asList(arr) : java.util.Collections.emptyList();
        }

        paymentViewModel = new ViewModelProvider(requireActivity()).get(PaymentViewModel.class);
        orderViewModel = new ViewModelProvider(this).get(OrderViewModel.class);
        addressViewModel = new ViewModelProvider(this).get(AddressViewModel.class);

        setupTopBar();
        setupAddressSection();
        setupProductsSection();
        setupTotal();
        setupPaymentMethod();
        setupCheckoutButton();
        observeOrderResult();
        observeSavedShippingAddress();

        // On first entry to Payment, pull the user's saved shipping address from the
        // backend and use it as the default delivery address. After that, in-session
        // edits via AddressSelection take priority.
        if (!paymentViewModel.isAddressPrimed()) {
            addressViewModel.loadShippingAddress();
        }
    }

    private void observeSavedShippingAddress() {
        addressViewModel.getCurrentAddressData().observe(getViewLifecycleOwner(), result -> {
            if (!(result instanceof NetworkResult.Success)) return;
            if (paymentViewModel.isAddressPrimed()) return;
            paymentViewModel.primeFromSavedAddress(result.getData()); // may be null — that's fine
        });
    }

    private void setupTopBar() {
        binding.ivBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack());
    }

    private void setupAddressSection() {
        paymentViewModel.getSelectedAddress().observe(getViewLifecycleOwner(), address -> {
            if (address == null) return;
            binding.tvAddressLabel.setText(
                    address.getAddressTitle() == null || address.getAddressTitle().isEmpty()
                            ? "Address" : address.getAddressTitle());
            String detail = joinNonEmpty(", ",
                    address.getStreet(), address.getCity(), address.getState());
            binding.tvAddressDetail.setText(detail);
        });

        View.OnClickListener openAddressSelection = v ->
                NavHostFragment.findNavController(this)
                        .navigate(R.id.action_paymentFragment_to_addressSelectionFragment);

        binding.btnEditAddress.setOnClickListener(openAddressSelection);
        binding.addressCard.setOnClickListener(openAddressSelection);
    }

    private void setupProductsSection() {
        binding.tvProductsTitle.setText(getString(R.string.products_title, products.size()));
        binding.rvProducts.setLayoutManager(new LinearLayoutManager(requireContext()));
        PaymentProductAdapter adapter = new PaymentProductAdapter(products);
        adapter.setOnItemClickListener(item -> {
            PaymentFragmentDirections.ActionPaymentFragmentToProductDetailFragment action =
                    PaymentFragmentDirections.actionPaymentFragmentToProductDetailFragment(item.getProduct());
            NavHostFragment.findNavController(this).navigate(action);
        });
        binding.rvProducts.setAdapter(adapter);
    }

    private void setupTotal() {
        binding.tvTotalAmount.setText(com.example.app.Util.PriceUtils.formatSpannable(totalPrice));
    }

    private void setupPaymentMethod() {
        // Show default COD display on load
        updatePaymentMethodDisplay(selectedPaymentMethod);

        binding.cardPaymentMethod.setOnClickListener(v -> {
            PaymentMethodBottomSheet sheet = new PaymentMethodBottomSheet();
            sheet.setListener(method -> {
                selectedPaymentMethod = method;
                updatePaymentMethodDisplay(method);
            });
            sheet.show(getChildFragmentManager(), "payment_method");
        });
    }

    private void updatePaymentMethodDisplay(PaymentMethodBottomSheet.PaymentMethod method) {
        // COD: use cart icon as logo, show "Cash on Delivery" label
        binding.ivPaymentMethodLogoContainer.setBackgroundResource(R.drawable.bg_master_card_circle);
        binding.ivPaymentMethodLogo.setImageResource(R.drawable.cart_icon);
        binding.tvPaymentMethodName.setText(R.string.cod_label);
        binding.tvPaymentMethodNumber.setText(R.string.cod_subtitle);
    }

    private void setupCheckoutButton() {
        binding.btnCheckoutNow.setOnClickListener(v -> {
            Address address = paymentViewModel.getSelectedAddress().getValue();
            if (address == null) {
                Toast.makeText(requireContext(), getString(R.string.toast_select_address), Toast.LENGTH_SHORT).show();
                return;
            }
            if (products == null || products.isEmpty()) {
                Toast.makeText(requireContext(), getString(R.string.toast_cart_empty), Toast.LENGTH_SHORT).show();
                return;
            }
            binding.btnCheckoutNow.setEnabled(false);
            Order order = new Order(Status.Ordered.toString(), totalPrice, products, address);
            order.setPaymentMethod(selectedPaymentMethod.code);
            orderViewModel.placeOrder(order);
        });
    }

    private void observeOrderResult() {
        orderViewModel.getOrderData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                showOrderSuccess();
            } else if (result instanceof NetworkResult.Error) {
                binding.btnCheckoutNow.setEnabled(true);
                Toast.makeText(requireContext(),
                        "Error: " + result.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showOrderSuccess() {
        OrderSuccessBottomSheet sheet = new OrderSuccessBottomSheet();
        sheet.setListener(() -> {
            NavHostFragment.findNavController(PaymentFragment.this)
                    .popBackStack(R.id.cartFragment, false);
            if (requireActivity() instanceof com.example.app.UI.Activity.ShopActivity) {
                ((com.example.app.UI.Activity.ShopActivity) requireActivity()).navigateToProfileTab();
            }
        });
        sheet.show(getChildFragmentManager(), "order_success");
    }

    private String joinNonEmpty(String sep, String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p == null || p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(sep);
            sb.append(p);
        }
        return sb.toString();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
