package com.example.app.Fragment.Account;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.app.Util.NetworkResult;
import com.example.app.ViewModel.ReviewViewModel;
import com.example.app.databinding.BottomSheetLeaveReviewBinding;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class LeaveReviewBottomSheet extends BottomSheetDialogFragment {

    public interface OnReviewSubmitListener {
        void onSubmit(long orderId, float rating);
    }

    private static final String ARG_ORDER_ID   = "order_id";
    private static final String ARG_PRODUCT_ID = "product_id";

    private BottomSheetLeaveReviewBinding binding;
    private ReviewViewModel reviewViewModel;
    private OnReviewSubmitListener submitListener;
    private int selectedRating = 5;

    public static LeaveReviewBottomSheet newInstance(long orderId, long productId) {
        LeaveReviewBottomSheet sheet = new LeaveReviewBottomSheet();
        Bundle args = new Bundle();
        args.putLong(ARG_ORDER_ID, orderId);
        args.putLong(ARG_PRODUCT_ID, productId);
        sheet.setArguments(args);
        return sheet;
    }

    public void setSubmitListener(OnReviewSubmitListener listener) {
        this.submitListener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetLeaveReviewBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        reviewViewModel = new ViewModelProvider(this).get(ReviewViewModel.class);

        ImageView[] stars = {
            binding.ivStar1, binding.ivStar2, binding.ivStar3,
            binding.ivStar4, binding.ivStar5
        };

        updateStars(stars, selectedRating);

        for (int i = 0; i < stars.length; i++) {
            final int rating = i + 1;
            stars[i].setOnClickListener(v -> {
                selectedRating = rating;
                updateStars(stars, selectedRating);
            });
        }

        binding.btnClose.setOnClickListener(v -> dismiss());

        reviewViewModel.getSubmitStatus().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result instanceof NetworkResult.Loading) {
                binding.btnSubmit.setEnabled(false);
                binding.btnSubmit.setText("Đang gửi...");
            } else if (result instanceof NetworkResult.Success) {
                if (submitListener != null && getArguments() != null) {
                    long orderId = getArguments().getLong(ARG_ORDER_ID);
                    submitListener.onSubmit(orderId, selectedRating);
                }
                reviewViewModel.resetSubmitStatus();
                dismiss();
            } else if (result instanceof NetworkResult.Error) {
                binding.btnSubmit.setEnabled(true);
                binding.btnSubmit.setText("Submit");
                Toast.makeText(requireContext(),
                        ((NetworkResult.Error<?>) result).getMessage(),
                        Toast.LENGTH_SHORT).show();
                reviewViewModel.resetSubmitStatus();
            }
        });

        binding.btnSubmit.setOnClickListener(v -> {
            if (getArguments() == null) return;
            long orderId   = getArguments().getLong(ARG_ORDER_ID);
            long productId = getArguments().getLong(ARG_PRODUCT_ID);
            String comment = binding.etReview.getText() != null
                    ? binding.etReview.getText().toString().trim()
                    : "";
            reviewViewModel.submitReview(orderId, productId, selectedRating,
                    comment.isEmpty() ? null : comment);
        });
    }

    private void updateStars(ImageView[] stars, int rating) {
        for (int i = 0; i < stars.length; i++) {
            stars[i].setAlpha(i < rating ? 1.0f : 0.3f);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
