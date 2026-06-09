package com.example.app.Fragment.Auth;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.app.Fragment.Dialog.CreateNewPasswordBottomSheet;
import com.example.app.R;
import com.example.app.ViewModel.AuthViewModel;
import com.example.app.databinding.FragmentVerificationBinding;

public class VerificationFragment extends Fragment {
    private FragmentVerificationBinding binding;
    private AuthViewModel viewModel;
    private String email;
    private boolean isPasswordReset;

    private static final int OTP_LENGTH = 6; // backend generates 6-digit OTP
    private boolean passwordSheetOpen = false; // guard against double-open

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentVerificationBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);

        if (getArguments() != null) {
            email    = getArguments().getString("email", "");
            isPasswordReset = getArguments().getBoolean("isPasswordReset", false);
        }

        // Show which email the OTP was sent to so user uses the right inbox
        if (email != null && !email.isEmpty()) {
            binding.tvEmail.setText(email);
        }

        setupOtpNavigation();
        highlightResendWord();

        binding.ivBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());

        binding.btnSubmit.setOnClickListener(v -> {
            String otp = getOtpCode();
            if (otp.length() < OTP_LENGTH) {
                binding.etOtp1.setError("Vui lòng nhập đủ " + OTP_LENGTH + " chữ số");
                return;
            }
            if (isPasswordReset) {
                openCreateNewPassword(otp);
            } else {
                showRegisterSuccess();
            }
        });

        binding.tvResend.setOnClickListener(v -> {
            if (isPasswordReset && email != null && !email.isEmpty()) {
                clearOtp();
                binding.etOtp1.requestFocus();
                viewModel.forgotPassword(email);
                // Warn user explicitly to use the NEW code — old code is now invalid
                Toast.makeText(requireContext(),
                        "Đã gửi mã mới tới " + email + ". Vui lòng dùng mã trong email MỚI NHẤT.",
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    /** Colour only the "Resend" word in the primary violet, leaving the rest grey. */
    private void highlightResendWord() {
        CharSequence full = binding.tvResend.getText();
        String text = full.toString();
        int idx = text.toLowerCase(java.util.Locale.US).lastIndexOf("resend");
        if (idx < 0) return;
        android.text.SpannableString span = new android.text.SpannableString(text);
        int color = androidx.core.content.ContextCompat.getColor(
                requireContext(), R.color.kutuku_primary);
        span.setSpan(new android.text.style.ForegroundColorSpan(color),
                idx, idx + "resend".length(),
                android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        span.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
                idx, idx + "resend".length(),
                android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        binding.tvResend.setText(span);
    }

    private void setupOtpNavigation() {
        EditText[] boxes = {
            binding.etOtp1, binding.etOtp2, binding.etOtp3,
            binding.etOtp4, binding.etOtp5, binding.etOtp6
        };

        for (int i = 0; i < boxes.length; i++) {
            final int index = i;
            boxes[i].addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int c, int a) {}
                @Override public void afterTextChanged(Editable s) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (s.length() == 1 && index < boxes.length - 1) {
                        boxes[index + 1].requestFocus();
                    } else if (s.length() == 0 && index > 0) {
                        boxes[index - 1].requestFocus();
                    }
                    // Auto-submit when last (6th) box is filled
                    if (index == boxes.length - 1 && s.length() == 1) {
                        String otp = getOtpCode();
                        if (otp.length() == OTP_LENGTH && isPasswordReset) {
                            openCreateNewPassword(otp);
                        }
                    }
                }
            });
        }
    }

    private String getOtpCode() {
        return binding.etOtp1.getText().toString()
             + binding.etOtp2.getText().toString()
             + binding.etOtp3.getText().toString()
             + binding.etOtp4.getText().toString()
             + binding.etOtp5.getText().toString()
             + binding.etOtp6.getText().toString();
    }

    private void clearOtp() {
        binding.etOtp1.setText("");
        binding.etOtp2.setText("");
        binding.etOtp3.setText("");
        binding.etOtp4.setText("");
        binding.etOtp5.setText("");
        binding.etOtp6.setText("");
    }

    private void openCreateNewPassword(String otp) {
        if (passwordSheetOpen) return; // prevent double-sheet (auto-submit + button race)
        passwordSheetOpen = true;
        CreateNewPasswordBottomSheet sheet = CreateNewPasswordBottomSheet.newInstance(
                email, otp,
                () -> NavHostFragment.findNavController(VerificationFragment.this)
                        .navigate(R.id.action_verificationFragment_to_loginFragment)
        );
        sheet.show(getChildFragmentManager(), sheet.getTag());
        // Reset guard when sheet is dismissed
        sheet.getParentFragmentManager().registerFragmentLifecycleCallbacks(
                new androidx.fragment.app.FragmentManager.FragmentLifecycleCallbacks() {
                    @Override
                    public void onFragmentDestroyed(@NonNull androidx.fragment.app.FragmentManager fm,
                                                   @NonNull androidx.fragment.app.Fragment f) {
                        if (f == sheet) {
                            passwordSheetOpen = false;
                            fm.unregisterFragmentLifecycleCallbacks(this);
                        }
                    }
                }, false);
    }

    private void showRegisterSuccess() {
        RegisterSuccessBottomSheet bottomSheet = new RegisterSuccessBottomSheet();
        bottomSheet.show(getChildFragmentManager(), bottomSheet.getTag());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
