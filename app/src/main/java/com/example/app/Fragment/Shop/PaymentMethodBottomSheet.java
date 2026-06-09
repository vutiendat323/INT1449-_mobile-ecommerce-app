package com.example.app.Fragment.Shop;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.app.R;
import com.example.app.databinding.BottomSheetPaymentMethodBinding;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class PaymentMethodBottomSheet extends BottomSheetDialogFragment {

    /** Supported payment methods. COD is the only real one for now. */
    public enum PaymentMethod {
        COD("COD", "Cash on Delivery", "Collected at delivery");

        public final String code;
        public final String label;
        public final String subtitle;

        PaymentMethod(String code, String label, String subtitle) {
            this.code     = code;
            this.label    = label;
            this.subtitle = subtitle;
        }
    }

    public interface OnPaymentConfirmedListener {
        void onPaymentConfirmed(PaymentMethod method);
    }

    private BottomSheetPaymentMethodBinding binding;
    private OnPaymentConfirmedListener listener;
    private PaymentMethod selectedMethod = PaymentMethod.COD;

    public void setListener(OnPaymentConfirmedListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetPaymentMethodBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Only COD is supported — the single row maps directly to it.
        binding.itemMastercard.setOnClickListener(v -> {
            selectedMethod = PaymentMethod.COD;
            refreshCheckboxes();
        });

        refreshCheckboxes();

        binding.btnConfirmPayment.setOnClickListener(v -> {
            if (listener != null) listener.onPaymentConfirmed(selectedMethod);
            dismiss();
        });
    }

    private void refreshCheckboxes() {
        binding.cbMastercard.setImageResource(
                selectedMethod == PaymentMethod.COD
                        ? R.drawable.ic_checkbox_checked
                        : R.drawable.ic_checkbox_unchecked);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
