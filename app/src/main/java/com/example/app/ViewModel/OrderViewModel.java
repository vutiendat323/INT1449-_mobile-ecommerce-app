package com.example.app.ViewModel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.app.Domain.Model.Order;
import com.example.app.Data.Repository.OrderRepository;
import com.example.app.Util.NetworkResult;

import java.util.List;

public class OrderViewModel extends ViewModel {
    private final OrderRepository orderRepository;

    private final LiveData<NetworkResult<Order>> orderData;
    private final LiveData<NetworkResult<List<Order>>> listOfOrderData;


    public OrderViewModel() {
        this.orderRepository = new OrderRepository();
        this.orderData = orderRepository.getOrderData();
        this.listOfOrderData = orderRepository.getListOfOrderData();
    }

    public void placeOrder(Order order) {
        orderRepository.placeOrder(order);
    }

    public void getListOfOrders() {
        orderRepository.getUserOrders();
    }

    public LiveData<NetworkResult<List<Order>>> getListOfOrderData() {
        return listOfOrderData;
    }

    public LiveData<NetworkResult<Order>> getOrderData() {
        return orderData;
    }

    public void cancelOrder(long orderId) {
        orderRepository.cancelOrder(orderId);
    }

    public LiveData<NetworkResult<Order>> getCancelData() {
        return orderRepository.getCancelData();
    }

    public void resetCancelData() {
        orderRepository.resetCancelData();
    }
}
