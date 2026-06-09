package com.example.app.Data.Repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.app.Domain.Model.Address;
import com.example.app.Domain.Model.Cart;
import com.example.app.Domain.Model.Order;
import com.example.app.Domain.Model.Product;
import com.example.app.Data.Remote.Api.APIClient;
import com.example.app.Data.Remote.Api.OrderApi;
import com.example.app.Data.Remote.Model.OrderItemResponse;
import com.example.app.Data.Remote.Model.OrderResponse;
import com.example.app.Data.Remote.Model.PlaceOrderRequest;
import com.example.app.Util.ApiErrorParser;
import com.example.app.Util.NetworkResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OrderRepository {
    private final OrderApi orderApi;
    private final MutableLiveData<NetworkResult<Order>> orderData = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<List<Order>>> listOfOrderData = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<Order>> cancelData = new MutableLiveData<>();

    public OrderRepository() {
        orderApi = APIClient.getClient().create(OrderApi.class);
    }

    private Order toOrder(OrderResponse r) {
        List<Cart> carts = new ArrayList<>();
        float myRating = 0f;
        for (OrderItemResponse item : r.getItems()) {
            if (item.getProduct() != null) {
                // Stamp the price actually paid (server snapshot) onto the line item so
                // order history reflects the paid price, not the live catalogue price.
                Product prod = ProductRepository.toProduct(item.getProduct());
                prod.setPrice(item.getUnitPrice());
                carts.add(new Cart(item.getSize(), item.getColor(), item.getQuantity(),
                        prod, item.getId()));
                // Take rating from the first item that has been reviewed
                if (myRating == 0f && item.getMyRating() != null) {
                    myRating = item.getMyRating();
                }
            }
        }
        Address address = extractAddress(r.getShippingAddress());
        Order order = new Order(r.getStatus(), (float) r.getTotalPrice(), carts, address,
                r.getCreatedAt() != null ? r.getCreatedAt() : "", r.getId());
        order.setMyRating(myRating);
        order.setPaymentMethod(r.getPaymentMethod());
        order.setPaymentStatus(r.getPaymentStatus());
        return order;
    }

    private Address extractAddress(Map<String, Object> map) {
        if (map == null) return new Address(0, "", "", "", "", "", "", "", "");
        String title = getString(map, "address_title");
        String fullName = getString(map, "full_name");
        String street = getString(map, "street");
        String city = getString(map, "city");
        String country = getString(map, "country");
        String phone = getString(map, "phone");
        String postcode = getString(map, "postcode");
        return new Address(0, title, fullName, street, phone, city, "", country, postcode);
    }

    private String getString(Map<String, Object> map, String key) {
        Object val = map.get(key);
        return val != null ? val.toString() : "";
    }

    public LiveData<NetworkResult<Order>> getOrderData() {
        return orderData;
    }

    public LiveData<NetworkResult<Order>> getCancelData() {
        return cancelData;
    }

    public void cancelOrder(long orderId) {
        cancelData.setValue(new NetworkResult.Loading<>());
        orderApi.cancelOrder(orderId).enqueue(new Callback<OrderResponse>() {
            @Override
            public void onResponse(Call<OrderResponse> call, Response<OrderResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    cancelData.postValue(new NetworkResult.Success<>(toOrder(response.body())));
                } else {
                    cancelData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<OrderResponse> call, Throwable t) {
                cancelData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void resetCancelData() {
        cancelData.postValue(null);
    }

    public LiveData<NetworkResult<List<Order>>> getListOfOrderData() {
        return listOfOrderData;
    }

    public void placeOrder(Order order) {
        orderData.setValue(new NetworkResult.Loading<>());
        String paymentMethod = order.getPaymentMethod();
        PlaceOrderRequest req;
        if (order.getAddress() != null && order.getAddress().getId() > 0) {
            req = new PlaceOrderRequest(order.getAddress().getId(), paymentMethod);
        } else if (order.getAddress() != null) {
            Map<String, Object> addrMap = new HashMap<>();
            Address a = order.getAddress();
            addrMap.put("address_title", a.getAddressTitle());
            addrMap.put("full_name", a.getFullName());
            addrMap.put("street", a.getStreet());
            addrMap.put("city", a.getCity());
            addrMap.put("country", a.getCountry());
            addrMap.put("phone", a.getPhone());
            addrMap.put("postcode", a.getPostcode());
            req = new PlaceOrderRequest(addrMap, paymentMethod);
        } else {
            req = new PlaceOrderRequest((Map<String, Object>) null, paymentMethod);
        }

        orderApi.placeOrder(req).enqueue(new Callback<OrderResponse>() {
            @Override
            public void onResponse(Call<OrderResponse> call, Response<OrderResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    orderData.setValue(new NetworkResult.Success<>(toOrder(response.body())));
                } else {
                    orderData.setValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<OrderResponse> call, Throwable t) {
                orderData.setValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void getUserOrders() {
        listOfOrderData.postValue(new NetworkResult.Loading<>());
        orderApi.getUserOrders().enqueue(new Callback<List<OrderResponse>>() {
            @Override
            public void onResponse(Call<List<OrderResponse>> call, Response<List<OrderResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Order> result = new ArrayList<>();
                    for (OrderResponse r : response.body()) result.add(toOrder(r));
                    listOfOrderData.postValue(new NetworkResult.Success<>(result));
                } else {
                    listOfOrderData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(Call<List<OrderResponse>> call, Throwable t) {
                listOfOrderData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }
}
