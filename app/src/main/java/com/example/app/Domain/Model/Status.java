package com.example.app.Domain.Model;

public enum Status {
    // Must mirror the backend OrderStatus enum exactly.
    Ordered,
    Confirmed,
    Shipped,
    Delivered,
    Cancelled;

    public static Status fromString(String status) {
        if (status == null) return Ordered;

        switch (status) {
            case "Ordered":
                return Ordered;
            case "Confirmed":
                return Confirmed;
            case "Shipped":
                return Shipped;
            case "Delivered":
                return Delivered;
            case "Cancelled": // backend sends "Cancelled" (2 L)
            case "Canceled":  // tolerate legacy 1-L just in case
                return Cancelled;
            default:
                return Ordered;
        }
    }
}
