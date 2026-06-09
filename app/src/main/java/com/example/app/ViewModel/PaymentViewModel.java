package com.example.app.ViewModel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.app.Domain.Model.Address;

public class PaymentViewModel extends ViewModel {

    // Starts null so the checkout guard forces the user to pick a real saved
    // address. Never seed a fabricated address — that would let an order be
    // placed against fake shipping details.
    private final MutableLiveData<Address> selectedAddress = new MutableLiveData<>(null);

    /**
     * True once we've attempted to load the user's saved shipping address from
     * the backend (regardless of whether one existed). Prevents PaymentFragment
     * from re-overriding the user's in-session choice on every re-entry.
     */
    private boolean addressPrimed = false;

    public LiveData<Address> getSelectedAddress() {
        return selectedAddress;
    }

    public void setSelectedAddress(Address address) {
        selectedAddress.setValue(address);
    }

    public boolean isAddressPrimed() {
        return addressPrimed;
    }

    /** Called once after the first backend round-trip for the saved shipping address. */
    public void primeFromSavedAddress(Address savedOrNull) {
        if (savedOrNull != null) {
            selectedAddress.setValue(savedOrNull);
        }
        addressPrimed = true;
    }

}
