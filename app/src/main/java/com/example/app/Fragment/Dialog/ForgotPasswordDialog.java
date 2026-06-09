package com.example.app.Fragment.Dialog;

import android.app.Dialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.content.res.ResourcesCompat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.app.R;
import com.example.app.databinding.DialogForgotPasswordBinding;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class ForgotPasswordDialog extends BottomSheetDialogFragment {
    private DialogForgotPasswordBinding binding;
    private OnEditTextDialogListener listener;

    public ForgotPasswordDialog() {}

    public ForgotPasswordDialog(OnEditTextDialogListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DialogForgotPasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        dialog.getBehavior().setSkipCollapsed(true);
        dialog.getBehavior().setFitToContents(true);
        dialog.setOnShowListener(d ->
            ((BottomSheetDialog) d).getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED)
        );
        return dialog;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Typeface tf = ResourcesCompat.getFont(requireContext(), R.font.poppins);
        binding.etEmail.setTypeface(tf);

        // Show green checkmark in real-time when email is valid
        binding.etEmail.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                boolean valid = android.util.Patterns.EMAIL_ADDRESS.matcher(s.toString().trim()).matches();
                binding.ivEmailCheck.setVisibility(valid ? View.VISIBLE : View.GONE);
            }
        });

        binding.btnSend.setOnClickListener(v -> {
            String email = binding.etEmail.getText().toString().trim();
            if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                binding.etEmail.setError("Email không hợp lệ");
                return;
            }
            // Disable button to prevent duplicate requests; dismiss after triggering
            binding.btnSend.setEnabled(false);
            binding.btnSend.setText("Đang gửi...");
            if (listener != null) listener.send(email);
            // Dismiss immediately — LoginFragment handles Success/Error via observer
            dismiss();
        });

        binding.btnCancel.setOnClickListener(v -> dismiss());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
