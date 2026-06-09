package com.example.app.Fragment.Shop;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.bumptech.glide.Glide;
import com.example.app.Domain.Model.User;
import com.example.app.R;
import com.example.app.Util.NetworkResult;
import com.example.app.ViewModel.AccountViewModel;
import com.example.app.databinding.FragmentEditProfileBinding;

public class EditProfileFragment extends Fragment {

    private FragmentEditProfileBinding binding;
    private AccountViewModel accountViewModel;
    private Uri pendingAvatarUri = null;
    private boolean isSaving = false;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    pendingAvatarUri = uri;
                    Glide.with(this)
                            .load(uri)
                            .circleCrop()
                            .placeholder(R.drawable.profile)
                            .into(binding.ivProfilePhoto);
                }
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentEditProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        accountViewModel = new ViewModelProvider(requireActivity()).get(AccountViewModel.class);

        observeUserData();
        observeUpdateResult();
        setupClickListeners();
    }

    private void observeUserData() {
        accountViewModel.getProfileData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                User user = ((NetworkResult.Success<User>) result).getData();
                if (user != null) {
                    binding.etUsername.setText(user.getUsername());
                    binding.etEmail.setText(user.getEmail());
                    if (user.getFullName() != null) binding.etFullName.setText(user.getFullName());
                    if (user.getPhone() != null) binding.etPhone.setText(user.getPhone());

                    if (user.getImage() != null && !user.getImage().isEmpty()) {
                        Glide.with(this)
                                .load(user.getImage())
                                .placeholder(R.drawable.profile)
                                .error(R.drawable.profile)
                                .into(binding.ivProfilePhoto);
                    }
                }
            }
        });
    }

    private void observeUpdateResult() {
        accountViewModel.getUpdateProfileData().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result instanceof NetworkResult.Loading) {
                loading(true);
            } else if (result instanceof NetworkResult.Success) {
                loading(false);
                accountViewModel.resetUpdateProfile();
                Toast.makeText(requireContext(), getString(R.string.toast_profile_updated), Toast.LENGTH_SHORT).show();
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

        binding.btnMore.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(requireContext(), v);
            popup.getMenu().add(0, 1, 0, "Discard changes");
            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == 1) {
                    NavHostFragment.findNavController(EditProfileFragment.this).popBackStack();
                    return true;
                }
                return false;
            });
            popup.show();
        });

        binding.btnCamera.setOnClickListener(v ->
                pickImageLauncher.launch("image/*"));

        binding.btnSaveChanges.setOnClickListener(v -> saveProfile());
    }

    private void saveProfile() {
        if (isSaving) return;  // guard against double-tap while the request is in flight

        String fullName = binding.etFullName.getText().toString().trim();
        String phone    = binding.etPhone.getText().toString().trim();
        String fn = fullName.isEmpty() ? null : fullName;
        String ph = phone.isEmpty()    ? null : phone;

        if (pendingAvatarUri != null) {
            accountViewModel.uploadAvatarAndSave(requireContext(), pendingAvatarUri, fn, ph);
        } else {
            accountViewModel.updateProfile(fn, ph, null);
        }
    }

    private void loading(boolean isLoading) {
        isSaving = isLoading;
        // Keep the button purple (don't use setEnabled, which greys it out) — the
        // double-tap guard in saveProfile() prevents duplicate submits instead.
        // Hide the label while the spinner shows so they don't overlap.
        binding.btnSaveChanges.setText(isLoading ? "" : getString(R.string.ep_save_changes));
        binding.pbSaving.setVisibility(isLoading ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
