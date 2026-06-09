package com.example.app.Data.Remote.Model;

import com.google.gson.annotations.SerializedName;

/** Mirrors the backend NotificationPreferences schema (notifications/preferences). */
public class NotificationPreferences {
    @SerializedName("notif_payment")        private Boolean notifPayment;
    @SerializedName("notif_tracking")       private Boolean notifTracking;
    @SerializedName("notif_complete_order") private Boolean notifCompleteOrder;
    @SerializedName("notif_enabled")        private Boolean notifEnabled;

    public NotificationPreferences() {}

    public NotificationPreferences(Boolean payment, Boolean tracking,
                                   Boolean completeOrder, Boolean enabled) {
        this.notifPayment = payment;
        this.notifTracking = tracking;
        this.notifCompleteOrder = completeOrder;
        this.notifEnabled = enabled;
    }

    public boolean isPayment()       { return notifPayment == null || notifPayment; }
    public boolean isTracking()      { return notifTracking == null || notifTracking; }
    public boolean isCompleteOrder() { return notifCompleteOrder == null || notifCompleteOrder; }
    public boolean isEnabled()       { return notifEnabled == null || notifEnabled; }

    public void setPayment(boolean v)       { this.notifPayment = v; }
    public void setTracking(boolean v)      { this.notifTracking = v; }
    public void setCompleteOrder(boolean v) { this.notifCompleteOrder = v; }
    public void setEnabled(boolean v)       { this.notifEnabled = v; }
}
