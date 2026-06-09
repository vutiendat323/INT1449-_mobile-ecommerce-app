package com.example.app.Fragment.Shop;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.app.Data.Remote.Api.APIClient;
import com.example.app.R;
import com.example.app.UI.Activity.AuthActivity;
import com.example.app.Util.TokenManager;
import com.example.app.databinding.DialogLogoutBinding;
import com.example.app.databinding.FragmentProfileBinding;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupClickListeners();

        // Reflect the currently-active language next to the Language row.
        String lang = com.example.app.Util.LocaleHelper.getSavedLanguage(requireContext());
        binding.tvCurrentLanguage.setText(
                com.example.app.Util.LocaleHelper.LANG_VI.equals(lang)
                        ? R.string.lang_name_vietnamese
                        : R.string.lang_name_english);
    }

    private void setupClickListeners() {
        binding.btnBack.setVisibility(View.GONE);

        binding.btnMore.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(requireContext(), v);
            popup.getMenu().add(0, 1, 0, "Send feedback");
            popup.getMenu().add(0, 2, 1, "About");
            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == 1) {
                    Intent intent = new Intent(Intent.ACTION_SEND);
                    intent.setType("message/rfc822");
                    intent.putExtra(Intent.EXTRA_EMAIL, new String[]{"support@kutuku.app"});
                    intent.putExtra(Intent.EXTRA_SUBJECT, "Feedback – Kutuku App");
                    try {
                        startActivity(Intent.createChooser(intent, "Send feedback via..."));
                    } catch (android.content.ActivityNotFoundException e) {
                        Toast.makeText(requireContext(), getString(R.string.toast_no_email_app), Toast.LENGTH_SHORT).show();
                    }
                    return true;
                } else if (item.getItemId() == 2) {
                    Toast.makeText(requireContext(), "Kutuku  ·  Version 0.0.1", Toast.LENGTH_SHORT).show();
                    return true;
                }
                return false;
            });
            popup.show();
        });

        binding.rowEditProfile.setOnClickListener(v ->
                navigateChild(R.id.editProfileFragment));
        binding.rowChangePassword.setOnClickListener(v ->
                navigateChild(R.id.changePasswordFragment));
        binding.rowNotification.setOnClickListener(v ->
                navigateChild(R.id.notificationSettingsFragment));
        binding.rowOrders.setOnClickListener(v ->
                navigateChild(R.id.ordersFragment));
        binding.rowShippingAddress.setOnClickListener(v ->
                navigateChild(R.id.shippingAddressFragment));
        binding.rowLanguage.setOnClickListener(v ->
                navigateChild(R.id.languageFragment));
        binding.rowLegal.setOnClickListener(v ->
                navigateChild(R.id.legalFragment));

        binding.rowLogout.setOnClickListener(v -> showLogoutDialog());
    }

    private void navigateChild(int destinationId) {
        NavController nc = NavHostFragment.findNavController(this);
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.profileFragment, false)
                .build();
        nc.navigate(destinationId, null, options);
    }

    private void showLogoutDialog() {
        Dialog dialog = new Dialog(requireContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        DialogLogoutBinding dialogBinding = DialogLogoutBinding.inflate(getLayoutInflater());
        dialog.setContentView(dialogBinding.getRoot());

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            dialog.getWindow().setLayout(
                    (int) (getResources().getDisplayMetrics().widthPixels * 0.9),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        dialogBinding.btnClose.setOnClickListener(v -> dialog.dismiss());
        dialogBinding.btnCancel.setOnClickListener(v -> dialog.dismiss());

        dialogBinding.tvLogOut.setOnClickListener(v -> {
            dialog.dismiss();
            APIClient.clearToken();
            TokenManager.clearToken(requireContext());
            Intent intent = new Intent(requireActivity(), AuthActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            requireActivity().finish();
        });

        dialog.show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
