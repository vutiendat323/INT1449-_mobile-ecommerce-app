package com.example.app.Fragment.Shop;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.appcompat.widget.PopupMenu;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.app.Adapter.AddressChipAdapter;
import com.example.app.Domain.Model.Address;
import com.example.app.R;
import com.example.app.Util.NetworkResult;
import com.example.app.ViewModel.AddressViewModel;
import com.example.app.databinding.FragmentShippingAddressBinding;

import java.util.List;

public class ShippingAddressFragment extends Fragment {

    private FragmentShippingAddressBinding binding;
    private AddressViewModel viewModel;
    private AddressChipAdapter chipAdapter;
    private String selectedCountry = "";
    private boolean defaultChecked = false;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getParentFragmentManager().setFragmentResultListener(
                CountryPickerFragment.RESULT_KEY, this,
                (requestKey, bundle) -> {
                    String name = bundle.getString(CountryPickerFragment.SELECTED_COUNTRY_KEY, "");
                    selectedCountry = name;
                    if (binding != null) {
                        binding.tvCountry.setText(name.isEmpty() ? "Chọn tỉnh / thành phố" : name);
                    }
                });
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentShippingAddressBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(AddressViewModel.class);

        chipAdapter = new AddressChipAdapter();
        binding.rvSavedAddresses.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.rvSavedAddresses.setAdapter(chipAdapter);
        chipAdapter.setEditListener((address, position) -> prefill(address));
        chipAdapter.setAddClickListener(this::clearForm);

        // Cho phép horizontal scroll khi RecyclerView nằm trong NestedScrollView
        binding.rvSavedAddresses.addOnItemTouchListener(new RecyclerView.OnItemTouchListener() {
            private float startX, startY;

            @Override
            public boolean onInterceptTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = e.getX();
                        startY = e.getY();
                        rv.getParent().requestDisallowInterceptTouchEvent(true);
                        break;
                    case MotionEvent.ACTION_MOVE:
                        float dx = Math.abs(e.getX() - startX);
                        float dy = Math.abs(e.getY() - startY);
                        // Nếu movement chủ yếu là dọc → trả quyền intercept lại cho NestedScrollView
                        if (dy > dx * 1.5f) {
                            rv.getParent().requestDisallowInterceptTouchEvent(false);
                        }
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        rv.getParent().requestDisallowInterceptTouchEvent(false);
                        break;
                }
                return false;
            }

            @Override
            public void onTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {}

            @Override
            public void onRequestDisallowInterceptTouchEvent(boolean b) {}
        });

        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(ShippingAddressFragment.this).popBackStack());

        // Toggle "make this default" checkbox
        binding.cbDefault.setOnClickListener(v -> {
            defaultChecked = !defaultChecked;
            updateDefaultCheck();
        });

        // Overflow menu: clear the form to enter a brand-new address
        binding.btnMore.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(requireContext(), v);
            popup.getMenu().add(0, 1, 0, "Add new address");
            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == 1) {
                    clearForm();
                    return true;
                }
                return false;
            });
            popup.show();
        });

        binding.rowCountry.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putString(CountryPickerFragment.ARG_CURRENT_COUNTRY, selectedCountry);
            NavHostFragment.findNavController(ShippingAddressFragment.this)
                    .navigate(R.id.action_shippingAddressFragment_to_countryPickerFragment, args);
        });

        binding.btnSave.setOnClickListener(v -> {
            Address addr = new Address(
                    binding.etAddress.getText().toString().trim(),
                    binding.etCity.getText().toString().trim(),
                    binding.etPostcode.getText().toString().trim(),
                    binding.etPhone.getText().toString().trim(),
                    selectedCountry
            );
            addr.setDefault(defaultChecked);
            binding.btnSave.setEnabled(false);
            viewModel.saveShippingAddress(addr);
        });

        observeViewModel();
        viewModel.loadShippingAddress();
        viewModel.loadUserAddresses();
    }

    private void observeViewModel() {
        viewModel.getCurrentAddressData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                Address a = result.getData();
                if (a == null) return;
                prefill(a);
            } else if (result instanceof NetworkResult.Error) {
                Toast.makeText(requireContext(),
                        "Could not load saved address: " + result.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getAddressListData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                List<Address> list = result.getData();
                boolean hasAddresses = list != null && !list.isEmpty();
                binding.savedAddressesSection.setVisibility(hasAddresses ? View.VISIBLE : View.GONE);
                chipAdapter.setItems(list);
            }
        });

        viewModel.getDeleteData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                viewModel.loadUserAddresses();
            } else if (result instanceof NetworkResult.Error) {
                Toast.makeText(requireContext(),
                        "Delete failed: " + result.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getAddressData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Loading) {
                binding.btnSave.setEnabled(false);
            } else if (result instanceof NetworkResult.Success) {
                Toast.makeText(requireContext(), getString(R.string.toast_shipping_saved),
                        Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(ShippingAddressFragment.this).popBackStack();
            } else if (result instanceof NetworkResult.Error) {
                binding.btnSave.setEnabled(true);
                Toast.makeText(requireContext(),
                        "Save failed: " + result.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getError().observe(getViewLifecycleOwner(), msg -> {
            if (msg == null || msg.isEmpty()) return;
            binding.btnSave.setEnabled(true);
            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
            viewModel.clearError();
        });
    }

    private void clearForm() {
        selectedCountry = "";
        binding.tvCountry.setText("Chọn tỉnh / thành phố");
        binding.etAddress.setText("");
        binding.etCity.setText("");
        binding.etPostcode.setText("");
        binding.etPhone.setText("");
        defaultChecked = false;
        updateDefaultCheck();
        binding.etAddress.requestFocus();
    }

    private void updateDefaultCheck() {
        binding.ivDefaultCheck.setImageResource(defaultChecked
                ? R.drawable.ic_check_square_checked
                : R.drawable.ic_check_square_unchecked);
    }

    private void prefill(Address a) {
        selectedCountry = a.getCountry() == null ? "" : a.getCountry();
        binding.tvCountry.setText(selectedCountry.isEmpty() ? "Chọn tỉnh / thành phố" : selectedCountry);
        binding.etAddress.setText(a.getStreet() == null ? "" : a.getStreet());
        binding.etCity.setText(a.getCity() == null ? "" : a.getCity());
        binding.etPostcode.setText(a.getPostcode() == null ? "" : a.getPostcode());
        binding.etPhone.setText(a.getPhone() == null ? "" : a.getPhone());
        defaultChecked = a.isDefault();
        updateDefaultCheck();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
