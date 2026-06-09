package com.example.app.Domain.Model;

public enum Status {
    Ordered,
    Canceled,
    Confirmed,
    Shipped,
    Delivered,
    Returned;

    public static Status fromString(String status) {
        if (status == null) return Returned;

        switch (status) {
            case "Ordered":
                return Ordered;
            case "Cancelled": // backend sends "Cancelled" (2 L)
            case "Canceled":  // backward compat (1 L)
                return Canceled;
            case "Confirmed":
                return Confirmed;
            case "Shipped":
                return Shipped;
            case "Delivered":
                return Delivered;
            default:
                return Returned;
        }
    }
}
