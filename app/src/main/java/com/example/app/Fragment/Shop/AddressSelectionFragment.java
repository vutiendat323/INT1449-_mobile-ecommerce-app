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

import com.example.app.Adapter.LocationAdapter;
import com.example.app.Domain.Model.Address;
import com.example.app.R;
import com.example.app.Util.NetworkResult;
import com.example.app.ViewModel.AddressViewModel;
import com.example.app.ViewModel.PaymentViewModel;
import com.example.app.databinding.FragmentAddressSelectionBinding;

import java.util.List;

public class AddressSelectionFragment extends Fragment {

    private FragmentAddressSelectionBinding binding;
    private PaymentViewModel paymentViewModel;
    private AddressViewModel addressViewModel;
    private LocationAdapter adapter;

    // Held while user is in CountryPickerFragment choosing a country for an edit.
    private Address pendingEditAddress = null;
    private int pendingEditPosition = -1;
    // True when the country pick belongs to the "Add new address" flow (not an edit).
    private boolean pendingIsAdd = false;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Must register in onCreate so the listener survives while CountryPickerFragment
        // is on top (this fragment's view is destroyed during that navigation).
        getParentFragmentManager().setFragmentResultListener(
                CountryPickerFragment.RESULT_KEY, this,
                (key, bundle) -> {
                    String country = bundle.getString(CountryPickerFragment.SELECTED_COUNTRY_KEY, "");
                    if (pendingEditAddress != null && (pendingIsAdd || pendingEditPosition >= 0)) {
                        // Rebuild the pending address with the newly chosen country.
                        Address updated = new Address(
                                pendingEditAddress.getId(),
                                nvl(pendingEditAddress.getAddressTitle()),
                                nvl(pendingEditAddress.getFullName()),
                                nvl(pendingEditAddress.getStreet()),
                                nvl(pendingEditAddress.getPhone()),
                                nvl(pendingEditAddress.getCity()),
                                nvl(pendingEditAddress.getState()),
                                country,
                                nvl(pendingEditAddress.getPostcode())
                        );
                        updated.setDefault(pendingEditAddress.isDefault());
                        pendingEditAddress = updated;
                        // binding is available again once onViewCreated ran.
                        if (pendingIsAdd) {
                            showAddSheet(updated);
                        } else {
                            showEditSheet(updated, pendingEditPosition);
                        }
                    }
                });
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentAddressSelectionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        paymentViewModel = new ViewModelProvider(requireActivity()).get(PaymentViewModel.class);
        addressViewModel = new ViewModelProvider(this).get(AddressViewModel.class);

        binding.ivBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack());

        // Show the currently-selected address (from PaymentViewModel) in the top field.
        Address current = paymentViewModel.getSelectedAddress().getValue();
        if (current != null && current.getCity() != null && !current.getCity().isEmpty()) {
            binding.tvCurrentLocation.setText(current.getCity());
        }

        adapter = new LocationAdapter();
        binding.rvLocations.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvLocations.setAdapter(adapter);

        observeAddresses();
        observeAddResult();
        observeUpdateResult();

        binding.btnAddNew.setOnClickListener(v ->
                showAddSheet(new Address(0, "", "", "", "", "", "", "", "")));

        binding.btnConfirm.setOnClickListener(v -> {
            Address selected = adapter.getSelected();
            if (selected == null) {
                Toast.makeText(requireContext(),
                        "No saved addresses yet. Add one in Settings → Shipping Address.",
                        Toast.LENGTH_LONG).show();
                return;
            }
            paymentViewModel.setSelectedAddress(selected);
            NavHostFragment.findNavController(this).popBackStack();
        });

        addressViewModel.loadUserAddresses();
    }

    private void observeAddresses() {
        addressViewModel.getAddressListData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Loading) {
                // keep current list during load
            } else if (result instanceof NetworkResult.Success) {
                List<Address> list = result.getData();
                adapter.setItems(list);
                preselectMatching(list);
                adapter.setListener((address, position) -> {
                    updateCurrentLocationField(address);
                    showEditSheet(address, position);
                });
            } else if (result instanceof NetworkResult.Error) {
                Toast.makeText(requireContext(),
                        "Could not load saved addresses: " + result.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showEditSheet(Address address, int position) {
        EditAddressBottomSheet sheet = EditAddressBottomSheet.newInstance(address);

        sheet.setListener(edited -> {
            adapter.updateItemAt(position, edited);
            adapter.setSelected(position);
            updateCurrentLocationField(edited);
            pendingEditAddress = null;
            pendingEditPosition = -1;
            if (edited.getId() > 0) {
                addressViewModel.updateAddress(edited);
            }
        });

        sheet.setCountryPickListener((currentFormState, currentCountry) -> {
            // Save form state so we can restore it when coming back from picker.
            pendingEditAddress = currentFormState;
            pendingEditPosition = position;
            pendingIsAdd = false;
            sheet.dismiss();
            Bundle args = new Bundle();
            args.putString(CountryPickerFragment.ARG_CURRENT_COUNTRY, currentCountry);
            NavHostFragment.findNavController(AddressSelectionFragment.this)
                    .navigate(R.id.action_addressSelectionFragment_to_countryPickerFragment, args);
        });

        sheet.show(getChildFragmentManager(), "edit_address");
    }

    /** Opens the bottom sheet to enter a brand-new address; persists it via the API. */
    private void showAddSheet(Address seed) {
        EditAddressBottomSheet sheet = EditAddressBottomSheet.newInstance(seed, true);

        sheet.setListener(edited -> {
            pendingEditAddress = null;
            pendingEditPosition = -1;
            pendingIsAdd = false;
            // Persist the new address; list reloads via observeAddResult on success.
            addressViewModel.saveShippingAddress(edited);
        });

        sheet.setCountryPickListener((currentFormState, currentCountry) -> {
            pendingEditAddress = currentFormState;
            pendingIsAdd = true;
            sheet.dismiss();
            Bundle args = new Bundle();
            args.putString(CountryPickerFragment.ARG_CURRENT_COUNTRY, currentCountry);
            NavHostFragment.findNavController(AddressSelectionFragment.this)
                    .navigate(R.id.action_addressSelectionFragment_to_countryPickerFragment, args);
        });

        sheet.show(getChildFragmentManager(), "add_address");
    }

    private void observeUpdateResult() {
        addressViewModel.getUpdateData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                addressViewModel.clearUpdateData();
                addressViewModel.loadUserAddresses();
            } else if (result instanceof NetworkResult.Error) {
                addressViewModel.clearUpdateData();
                Toast.makeText(requireContext(),
                        "Could not save changes: " + result.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void observeAddResult() {
        addressViewModel.getAddressData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                Toast.makeText(requireContext(), getString(R.string.toast_address_added), Toast.LENGTH_SHORT).show();
                addressViewModel.loadUserAddresses();
            } else if (result instanceof NetworkResult.Error) {
                Toast.makeText(requireContext(),
                        "Could not add address: " + result.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });

        addressViewModel.getError().observe(getViewLifecycleOwner(), msg -> {
            if (msg == null || msg.isEmpty()) return;
            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
            addressViewModel.clearError();
        });
    }

    /** Pre-select the address that matches the one currently active on the Payment screen. */
    private void preselectMatching(List<Address> list) {
        if (list == null || list.isEmpty()) return;
        Address active = paymentViewModel.getSelectedAddress().getValue();
        if (active == null) {
            adapter.setSelected(list.size() - 1);
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId() == active.getId() && active.getId() != 0) {
                adapter.setSelected(i);
                return;
            }
        }
        adapter.setSelected(list.size() - 1);
    }

    private void updateCurrentLocationField(Address address) {
        if (binding == null) return;
        String city = address != null ? address.getCity() : null;
        if (city != null && !city.isEmpty()) {
            binding.tvCurrentLocation.setText(city);
        }
    }

    private static String nvl(String s) {
        return s != null ? s : "";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
