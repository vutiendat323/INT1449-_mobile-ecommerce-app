package com.example.app.Data.Repository;

import androidx.lifecycle.MutableLiveData;

import com.example.app.Domain.Model.Address;
import com.example.app.Data.Remote.Api.APIClient;
import com.example.app.Data.Remote.Api.AccountApi;
import com.example.app.Data.Remote.Model.AddressResponse;
import com.example.app.Util.NetworkResult;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BillingRepository {
    private final AccountApi accountApi;
    MutableLiveData<NetworkResult<List<Address>>> listOfAddressData = new MutableLiveData<>();

    public BillingRepository() {
        this.accountApi = APIClient.getClient().create(AccountApi.class);
    }

    private Address toAddress(AddressResponse r) {
        return new Address(r.getId(), r.getAddressTitle(), r.getFullName(),
                r.getStreet(), r.getPhone(), r.getCity(), "", r.getCountry(), r.getPostcode());
    }

    public void getAddresses() {
        listOfAddressData.setValue(new NetworkResult.Loading<>());
        accountApi.getUserAddresses().enqueue(new Callback<List<AddressResponse>>() {
            @Override
            public void onResponse(Call<List<AddressResponse>> call, Response<List<AddressResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Address> result = new ArrayList<>();
                    for (AddressResponse r : response.body()) result.add(toAddress(r));
                    listOfAddressData.setValue(new NetworkResult.Success<>(result));
                } else {
                    listOfAddressData.setValue(new NetworkResult.Error<>("Unknown error", null));
                }
            }

            @Override
            public void onFailure(Call<List<AddressResponse>> call, Throwable t) {
                listOfAddressData.setValue(new NetworkResult.Error<>(t.getMessage(), null));
            }
        });
    }

    public MutableLiveData<NetworkResult<List<Address>>> getListOfAddressData() {
        return listOfAddressData;
    }
}
