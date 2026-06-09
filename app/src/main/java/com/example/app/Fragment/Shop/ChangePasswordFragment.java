package com.example.app.Fragment.Shop;

import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.app.R;
import com.example.app.Util.NetworkResult;
import com.example.app.ViewModel.AuthViewModel;
import com.example.app.databinding.FragmentChangePasswordBinding;

public class ChangePasswordFragment extends Fragment {

    private FragmentChangePasswordBinding binding;
    private AuthViewModel viewModel;
    private boolean isCurrentPasswordVisible = false;
    private boolean isNewPasswordVisible = false;
    private boolean isConfirmPasswordVisible = false;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentChangePasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);
        setupClickListeners();
        observeChangePassword();
    }

    private void observeChangePassword() {
        viewModel.getChangePasswordData().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result instanceof NetworkResult.Loading) {
                loading(true);
            } else if (result instanceof NetworkResult.Success) {
                loading(false);
                Toast.makeText(requireContext(), getString(R.string.toast_pw_changed), Toast.LENGTH_SHORT).show();
                viewModel.resetChangePassword();
                NavHostFragment.findNavController(this).popBackStack();
            } else if (result instanceof NetworkResult.Error) {
                loading(false);
                Toast.makeText(requireContext(), result.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setupClickListeners() {
        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack());

        binding.btnMore.setOnClickListener(v ->
                Toast.makeText(requireContext(), "More options", Toast.LENGTH_SHORT).show());

        binding.btnToggleCurrentPassword.setOnClickListener(v -> {
            isCurrentPasswordVisible = !isCurrentPasswordVisible;
            binding.etCurrentPassword.setTransformationMethod(isCurrentPasswordVisible
                    ? HideReturnsTransformationMethod.getInstance()
                    : PasswordTransformationMethod.getInstance());
            binding.btnToggleCurrentPassword.setImageResource(
                    isCurrentPasswordVisible ? R.drawable.ic_eye_on : R.drawable.ic_eye_off);
            binding.etCurrentPassword.setSelection(binding.etCurrentPassword.getText().length());
        });

        binding.btnToggleNewPassword.setOnClickListener(v -> {
            isNewPasswordVisible = !isNewPasswordVisible;
            binding.etNewPassword.setTransformationMethod(isNewPasswordVisible
                    ? HideReturnsTransformationMethod.getInstance()
                    : PasswordTransformationMethod.getInstance());
            binding.btnToggleNewPassword.setImageResource(
                    isNewPasswordVisible ? R.drawable.ic_eye_on : R.drawable.ic_eye_off);
            binding.etNewPassword.setSelection(binding.etNewPassword.getText().length());
        });

        binding.btnToggleConfirmPassword.setOnClickListener(v -> {
            isConfirmPasswordVisible = !isConfirmPasswordVisible;
            binding.etConfirmPassword.setTransformationMethod(isConfirmPasswordVisible
                    ? HideReturnsTransformationMethod.getInstance()
                    : PasswordTransformationMethod.getInstance());
            binding.btnToggleConfirmPassword.setImageResource(
                    isConfirmPasswordVisible ? R.drawable.ic_eye_on : R.drawable.ic_eye_off);
            binding.etConfirmPassword.setSelection(binding.etConfirmPassword.getText().length());
        });

        binding.btnChangeNow.setOnClickListener(v -> validateAndChangePassword());
    }

    private void validateAndChangePassword() {
        String currentPassword = binding.etCurrentPassword.getText().toString().trim();
        String newPassword = binding.etNewPassword.getText().toString().trim();
        String confirmPassword = binding.etConfirmPassword.getText().toString().trim();

        if (currentPassword.isEmpty()) {
            Toast.makeText(requireContext(), getString(R.string.toast_enter_current_pw), Toast.LENGTH_SHORT).show();
            return;
        }
        if (newPassword.isEmpty()) {
            Toast.makeText(requireContext(), getString(R.string.toast_enter_new_pw), Toast.LENGTH_SHORT).show();
            return;
        }
        if (newPassword.length() < 6) {
            Toast.makeText(requireContext(), getString(R.string.toast_pw_min), Toast.LENGTH_SHORT).show();
            return;
        }
        if (!newPassword.equals(confirmPassword)) {
            Toast.makeText(requireContext(), getString(R.string.toast_pw_mismatch), Toast.LENGTH_SHORT).show();
            return;
        }

        viewModel.changePassword(currentPassword, newPassword, confirmPassword);
    }

    private void loading(boolean isLoading) {
        binding.btnChangeNow.setEnabled(!isLoading);
        binding.btnChangeNow.setText(isLoading ? "" : "Change Now");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
