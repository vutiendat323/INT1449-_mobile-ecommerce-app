package com.example.app.Data.Repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.app.Domain.Model.Address;
import com.example.app.Data.Remote.Api.APIClient;
import com.example.app.Data.Remote.Api.AccountApi;
import com.example.app.Data.Remote.Model.AddressResponse;
import com.example.app.Util.ApiErrorParser;
import com.example.app.Util.NetworkResult;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AddressRepository {
    private final AccountApi accountApi;
    private final MutableLiveData<NetworkResult<Address>> addressData = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<Address>> currentAddressData = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<List<Address>>> addressListData = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<Boolean>> deleteData = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<Address>> setDefaultData = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<Address>> updateData = new MutableLiveData<>();

    public AddressRepository() {
        accountApi = APIClient.getClient().create(AccountApi.class);
    }

    private Address toAddress(AddressResponse r) {
        Address a = new Address(r.getId(), r.getAddressTitle(), r.getFullName(),
                r.getStreet(), r.getPhone(), r.getCity(), "", r.getCountry(), r.getPostcode());
        a.setDefault(r.isDefault());
        return a;
    }

    private AddressResponse fromAddress(Address a) {
        return new AddressResponse(a.getAddressTitle(), a.getFullName(), a.getStreet(),
                a.getCity(), a.getCountry(), a.getPhone(), a.getPostcode(), a.isDefault());
    }

    public void addAddress(Address address) {
        addressData.setValue(new NetworkResult.Loading<>());
        accountApi.addAddress(fromAddress(address)).enqueue(new Callback<AddressResponse>() {
            @Override
            public void onResponse(Call<AddressResponse> call, Response<AddressResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    addressData.postValue(new NetworkResult.Success<>(toAddress(response.body())));
                } else {
                    addressData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<AddressResponse> call, Throwable t) {
                addressData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void getShippingAddress() {
        currentAddressData.setValue(new NetworkResult.Loading<>());
        accountApi.getUserAddresses().enqueue(new Callback<List<AddressResponse>>() {
            @Override
            public void onResponse(Call<List<AddressResponse>> call, Response<List<AddressResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Address found = null;
                    for (AddressResponse r : response.body()) {
                        if (r.isDefault()) { found = toAddress(r); break; }
                    }
                    if (found == null && !response.body().isEmpty()) {
                        found = toAddress(response.body().get(0));
                    }
                    currentAddressData.postValue(new NetworkResult.Success<>(found));
                } else {
                    currentAddressData.postValue(new NetworkResult.Error<>(
                            ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<List<AddressResponse>> call, Throwable t) {
                currentAddressData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void loadUserAddresses() {
        addressListData.setValue(new NetworkResult.Loading<>());
        accountApi.getUserAddresses().enqueue(new Callback<List<AddressResponse>>() {
            @Override
            public void onResponse(Call<List<AddressResponse>> call, Response<List<AddressResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Address> result = new ArrayList<>();
                    for (AddressResponse r : response.body()) result.add(toAddress(r));
                    addressListData.postValue(new NetworkResult.Success<>(result));
                } else {
                    addressListData.postValue(new NetworkResult.Error<>(
                            ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<List<AddressResponse>> call, Throwable t) {
                addressListData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void setDefaultAddress(int id) {
        setDefaultData.setValue(new NetworkResult.Loading<>());
        accountApi.setDefaultAddress(id).enqueue(new Callback<AddressResponse>() {
            @Override
            public void onResponse(Call<AddressResponse> call, Response<AddressResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    setDefaultData.postValue(new NetworkResult.Success<>(toAddress(response.body())));
                } else {
                    setDefaultData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<AddressResponse> call, Throwable t) {
                setDefaultData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void deleteAddress(int id) {
        deleteData.setValue(new NetworkResult.Loading<>());
        accountApi.deleteAddress(id).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    deleteData.postValue(new NetworkResult.Success<>(true));
                } else {
                    deleteData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                deleteData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void updateAddress(Address address) {
        updateData.setValue(new NetworkResult.Loading<>());
        accountApi.updateAddress(address.getId(), fromAddress(address)).enqueue(new Callback<AddressResponse>() {
            @Override
            public void onResponse(Call<AddressResponse> call, Response<AddressResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    updateData.postValue(new NetworkResult.Success<>(toAddress(response.body())));
                } else {
                    updateData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }
            @Override
            public void onFailure(Call<AddressResponse> call, Throwable t) {
                updateData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void clearSetDefault() { setDefaultData.setValue(null); }
    public void clearDeleteData() { deleteData.setValue(null); }
    public void clearUpdateData() { updateData.setValue(null); }

    public LiveData<NetworkResult<Address>> getAddressData() { return addressData; }
    public LiveData<NetworkResult<Address>> getCurrentAddressData() { return currentAddressData; }
    public LiveData<NetworkResult<List<Address>>> getAddressListData() { return addressListData; }
    public LiveData<NetworkResult<Boolean>> getDeleteData() { return deleteData; }
    public LiveData<NetworkResult<Address>> getSetDefaultData() { return setDefaultData; }
    public LiveData<NetworkResult<Address>> getUpdateData() { return updateData; }
}
