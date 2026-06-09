package com.example.app.Fragment.Dialog;

import android.app.Dialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.app.R;
import com.example.app.Util.NetworkResult;
import com.example.app.ViewModel.AuthViewModel;
import com.example.app.databinding.DialogCreateNewPasswordBinding;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;


public class CreateNewPasswordBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_EMAIL = "email";
    private static final String ARG_OTP = "otp";

    public interface OnPasswordResetDoneListener {
        void onDone();
    }

    private DialogCreateNewPasswordBinding binding;
    private AuthViewModel viewModel;
    private boolean newPasswordVisible = false;
    private boolean confirmPasswordVisible = false;
    private OnPasswordResetDoneListener doneListener;

    public static CreateNewPasswordBottomSheet newInstance(
            String email, String otp, OnPasswordResetDoneListener listener) {
        CreateNewPasswordBottomSheet sheet = new CreateNewPasswordBottomSheet();
        sheet.doneListener = listener;
        Bundle args = new Bundle();
        args.putString(ARG_EMAIL, email);
        args.putString(ARG_OTP, otp);
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = DialogCreateNewPasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        dialog.setOnShowListener(d -> {
            View sheet = ((BottomSheetDialog) d)
                    .findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (sheet != null) {
                BottomSheetBehavior.from(sheet).setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        });
        return dialog;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);
        viewModel.resetResetPassword();

        String email = getArguments() != null ? getArguments().getString(ARG_EMAIL, "") : "";
        String otp   = getArguments() != null ? getArguments().getString(ARG_OTP, "")   : "";

        // Password visibility toggles
        binding.ivNewPasswordToggle.setOnClickListener(v -> {
            newPasswordVisible = !newPasswordVisible;
            binding.etNewPassword.setInputType(newPasswordVisible
                    ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            binding.ivNewPasswordToggle.setImageResource(
                    newPasswordVisible ? R.drawable.ic_eye_on : R.drawable.ic_eye_off);
            binding.etNewPassword.setSelection(binding.etNewPassword.getText().length());
        });

        binding.ivConfirmPasswordToggle.setOnClickListener(v -> {
            confirmPasswordVisible = !confirmPasswordVisible;
            binding.etConfirmPassword.setInputType(confirmPasswordVisible
                    ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            binding.ivConfirmPasswordToggle.setImageResource(
                    confirmPasswordVisible ? R.drawable.ic_eye_on : R.drawable.ic_eye_off);
            binding.etConfirmPassword.setSelection(binding.etConfirmPassword.getText().length());
        });

        // Observe reset result
        viewModel.getResetPasswordData().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result instanceof NetworkResult.Loading) {
                binding.btnChangePassword.setEnabled(false);
                binding.btnChangePassword.setText("Đang xử lý...");
            } else if (result instanceof NetworkResult.Success) {
                dismiss();
                if (doneListener != null) doneListener.onDone();
            } else if (result instanceof NetworkResult.Error) {
                binding.btnChangePassword.setEnabled(true);
                binding.btnChangePassword.setText(getString(R.string.btn_change_password));
                String msg = ((NetworkResult.Error<Void>) result).getMessage();
                binding.etNewPassword.setError(msg != null ? msg : "Có lỗi xảy ra");
            }
        });

        // Submit
        binding.btnChangePassword.setOnClickListener(v -> {
            String newPass = binding.etNewPassword.getText().toString().trim();
            String confirm = binding.etConfirmPassword.getText().toString().trim();

            if (newPass.length() < 6) {
                binding.etNewPassword.setError("Tối thiểu 6 ký tự");
                return;
            }
            if (!newPass.equals(confirm)) {
                binding.etConfirmPassword.setError("Mật khẩu không khớp");
                return;
            }
            viewModel.resetPassword(email, otp, newPass);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
