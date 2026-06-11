package com.example.app.Fragment.Shop;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.app.Domain.Model.Address;
import com.example.app.databinding.BottomSheetEditAddressBinding;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class EditAddressBottomSheet extends BottomSheetDialogFragment {

    public interface OnAddressEditedListener {
        void onAddressEdited(Address address);
    }

    /** Called when user taps the Country row; passes back the current form state
     *  so the host can navigate to CountryPickerFragment without losing edits. */
    public interface OnCountryPickRequest {
        void onPickCountry(Address currentFormState, String currentCountry);
    }

    private static final String ARG_ADDRESS = "address";
    private static final String ARG_IS_ADD = "is_add";

    private BottomSheetEditAddressBinding binding;
    private OnAddressEditedListener listener;
    private OnCountryPickRequest countryPickListener;

    private Address originalAddress;
    private String selectedCountry = "";
    private boolean defaultChecked = false;

    public static EditAddressBottomSheet newInstance(Address address) {
        return newInstance(address, false);
    }

    public static EditAddressBottomSheet newInstance(Address address, boolean isAdd) {
        EditAddressBottomSheet sheet = new EditAddressBottomSheet();
        Bundle args = new Bundle();
        args.putParcelable(ARG_ADDRESS, address);
        args.putBoolean(ARG_IS_ADD, isAdd);
        sheet.setArguments(args);
        return sheet;
    }

    public void setListener(OnAddressEditedListener listener) {
        this.listener = listener;
    }

    public void setCountryPickListener(OnCountryPickRequest listener) {
        this.countryPickListener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetEditAddressBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        originalAddress = getArguments() != null
                ? getArguments().getParcelable(ARG_ADDRESS)
                : null;

        boolean isAdd = getArguments() != null && getArguments().getBoolean(ARG_IS_ADD, false);
        binding.tvSheetTitle.setText(isAdd
                ? com.example.app.R.string.addr_new
                : com.example.app.R.string.addr_edit_title);
        binding.btnApply.setText(isAdd
                ? com.example.app.R.string.addr_add_save
                : com.example.app.R.string.addr_apply);

        selectedCountry = originalAddress != null ? nvl(originalAddress.getCountry()) : "";

        if (originalAddress != null) {
            binding.tvCountry.setText(selectedCountry.isEmpty()
                    ? getString(com.example.app.R.string.addr_choose_country) : selectedCountry);
            binding.etAddress.setText(nvl(originalAddress.getStreet()));
            binding.etCity.setText(nvl(originalAddress.getCity()));
            binding.etPostcode.setText(nvl(originalAddress.getPostcode()));
            binding.etPhone.setText(nvl(originalAddress.getPhone()));
            defaultChecked = originalAddress.isDefault();
        }
        updateDefaultCheck();

        binding.cbDefault.setOnClickListener(v -> {
            defaultChecked = !defaultChecked;
            updateDefaultCheck();
        });

        binding.rowCountry.setOnClickListener(v -> {
            if (countryPickListener != null) {
                countryPickListener.onPickCountry(buildCurrentAddress(), selectedCountry);
            }
        });

        binding.btnApply.setOnClickListener(v -> {
            if (listener != null) listener.onAddressEdited(buildCurrentAddress());
            dismiss();
        });
    }

    /** Call this to update the country field after returning from CountryPickerFragment. */
    public void setCountry(String country) {
        selectedCountry = country;
        if (binding != null) {
            binding.tvCountry.setText(country.isEmpty()
                    ? getString(com.example.app.R.string.addr_choose_country) : country);
        }
    }

    private Address buildCurrentAddress() {
        String street   = binding.etAddress.getText().toString().trim();
        String city     = binding.etCity.getText().toString().trim();
        String postcode = binding.etPostcode.getText().toString().trim();
        String phone    = binding.etPhone.getText().toString().trim();

        Address result = new Address(
                originalAddress != null ? originalAddress.getId() : 0,
                originalAddress != null ? nvl(originalAddress.getAddressTitle()) : "",
                originalAddress != null ? nvl(originalAddress.getFullName()) : "",
                street,
                phone,
                city,
                originalAddress != null ? nvl(originalAddress.getState()) : "",
                selectedCountry,
                postcode
        );
        result.setDefault(defaultChecked);
        return result;
    }

    private void updateDefaultCheck() {
        if (binding == null) return;
        binding.ivDefaultCheck.setImageResource(defaultChecked
                ? com.example.app.R.drawable.ic_check_square_checked
                : com.example.app.R.drawable.ic_check_square_unchecked);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private static String nvl(String s) {
        return s != null ? s : "";
    }
}
