package com.example.app.ViewModel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.app.Domain.Model.Address;
import com.example.app.Data.Repository.AddressRepository;
import com.example.app.Util.NetworkResult;

import java.util.List;

public class AddressViewModel extends ViewModel {
    private final AddressRepository repository;
    private final LiveData<NetworkResult<Address>> addressData;
    private final LiveData<NetworkResult<Address>> currentAddressData;
    private final LiveData<NetworkResult<List<Address>>> addressListData;
    private final LiveData<NetworkResult<Boolean>> deleteData;
    private final LiveData<NetworkResult<Address>> setDefaultData;
    private final LiveData<NetworkResult<Address>> updateData;
    private final MutableLiveData<String> error = new MutableLiveData<>();

    public AddressViewModel() {
        this.repository = new AddressRepository();
        this.addressData = repository.getAddressData();
        this.currentAddressData = repository.getCurrentAddressData();
        this.addressListData = repository.getAddressListData();
        this.deleteData = repository.getDeleteData();
        this.setDefaultData = repository.getSetDefaultData();
        this.updateData = repository.getUpdateData();
    }

    /** Legacy method used by the old multi-address flow. Kept so existing callers compile. */
    public void addAddress(Address address) {
        if (validateLegacyInputs(address)) {
            repository.addAddress(address);
        } else {
            error.setValue("All fields are required");
        }
    }

    /** Loads the most-recently saved address (the current shipping address). */
    public void loadShippingAddress() {
        repository.getShippingAddress();
    }

    /** Loads the user's saved addresses list (for the Payment edit-address picker). */
    public void loadUserAddresses() {
        repository.loadUserAddresses();
    }

    /** Validates + saves the shipping address. */
    public void saveShippingAddress(Address address) {
        String err = validateShippingInputs(address);
        if (err != null) {
            error.setValue(err);
            return;
        }
        repository.addAddress(address);
    }

    private boolean validateLegacyInputs(Address address) {
        return address.getAddressTitle() != null && !address.getAddressTitle().trim().isEmpty() &&
                address.getCity() != null && !address.getCity().trim().isEmpty() &&
                address.getPhone() != null && !address.getPhone().trim().isEmpty() &&
                address.getState() != null && !address.getState().trim().isEmpty() &&
                address.getFullName() != null && !address.getFullName().trim().isEmpty() &&
                address.getStreet() != null && !address.getStreet().trim().isEmpty();
    }

    private String validateShippingInputs(Address a) {
        if (isBlank(a.getCountry())) return "Please choose a country";
        if (isBlank(a.getStreet())) return "Address is required";
        if (isBlank(a.getCity())) return "Town / City is required";
        if (isBlank(a.getPostcode())) return "Postcode is required";
        if (isBlank(a.getPhone())) return "Phone Number is required";
        if (a.getPhone().replaceAll("\\D", "").length() < 6) return "Phone Number looks invalid";
        return null;
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    public LiveData<NetworkResult<Address>> getAddressData() {
        return addressData;
    }

    public LiveData<NetworkResult<Address>> getCurrentAddressData() {
        return currentAddressData;
    }

    public void selectAddress(int id) { repository.setDefaultAddress(id); }
    public void updateAddress(Address address) { repository.updateAddress(address); }
    public void clearSetDefault() { repository.clearSetDefault(); }
    public void clearDeleteData() { repository.clearDeleteData(); }
    public void clearUpdateData() { repository.clearUpdateData(); }

    public void deleteAddress(int id) {
        repository.deleteAddress(id);
    }

    public LiveData<NetworkResult<List<Address>>> getAddressListData() {
        return addressListData;
    }

    public LiveData<NetworkResult<Boolean>> getDeleteData() {
        return deleteData;
    }

    public LiveData<NetworkResult<Address>> getSetDefaultData() { return setDefaultData; }
    public LiveData<NetworkResult<Address>> getUpdateData() { return updateData; }

    public LiveData<String> getError() {
        return error;
    }

    public void clearError() {
        error.setValue(null);
    }
}
