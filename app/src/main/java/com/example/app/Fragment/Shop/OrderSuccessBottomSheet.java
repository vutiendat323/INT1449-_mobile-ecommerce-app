package com.example.app.Fragment.Shop;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.app.databinding.BottomSheetOrderSuccessBinding;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class OrderSuccessBottomSheet extends BottomSheetDialogFragment {

    public interface OnTrackingClickListener {
        void onTrackingClicked();
    }

    private BottomSheetOrderSuccessBinding binding;
    private OnTrackingClickListener listener;

    public void setListener(OnTrackingClickListener listener) {
        this.listener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setCancelable(false);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetOrderSuccessBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.btnOrderTracking.setOnClickListener(v -> {
            dismiss();
            if (listener != null) listener.onTrackingClicked();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
