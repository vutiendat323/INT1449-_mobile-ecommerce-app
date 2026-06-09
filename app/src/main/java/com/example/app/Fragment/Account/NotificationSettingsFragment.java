package com.example.app.Fragment.Account;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.app.Data.Remote.Model.NotificationPreferences;
import com.example.app.Util.NetworkResult;
import com.example.app.ViewModel.NotificationViewModel;
import com.example.app.databinding.FragmentNotificationSettingsBinding;

public class NotificationSettingsFragment extends Fragment {

    private static final String PREFS = "notif_prefs";
    private static final String KEY_PAYMENT        = "notif_payment";
    private static final String KEY_TRACKING       = "notif_tracking";
    private static final String KEY_COMPLETE_ORDER = "notif_complete_order";
    private static final String KEY_NOTIFICATION   = "notif_master";

    private FragmentNotificationSettingsBinding binding;
    private NotificationViewModel viewModel;
    private SharedPreferences prefs;

    // Guards against the toggle listeners firing while we set switches from server/cache.
    private boolean applyingRemote = false;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentNotificationSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(NotificationViewModel.class);
        prefs = requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);

        // Seed UI from the local cache first so it shows instantly, then sync from server.
        applySwitches(
                prefs.getBoolean(KEY_PAYMENT, true),
                prefs.getBoolean(KEY_TRACKING, true),
                prefs.getBoolean(KEY_COMPLETE_ORDER, true),
                prefs.getBoolean(KEY_NOTIFICATION, true));

        binding.switchPayment.setOnCheckedChangeListener((v, c) -> onToggle());
        binding.switchTracking.setOnCheckedChangeListener((v, c) -> onToggle());
        binding.switchCompleteOrder.setOnCheckedChangeListener((v, c) -> onToggle());
        binding.switchNotification.setOnCheckedChangeListener((v, c) -> onToggle());

        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack());

        observePreferences();
        viewModel.loadPreferences();
    }

    private void observePreferences() {
        viewModel.getPreferencesData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                NotificationPreferences p =
                        ((NetworkResult.Success<NotificationPreferences>) result).getData();
                if (p != null) {
                    applySwitches(p.isPayment(), p.isTracking(),
                            p.isCompleteOrder(), p.isEnabled());
                    cacheToPrefs(p.isPayment(), p.isTracking(),
                            p.isCompleteOrder(), p.isEnabled());
                }
            }
            // On error we keep the cached values already shown — no disruptive UI.
        });
    }

    /** Sets the four switches without triggering the save listeners. */
    private void applySwitches(boolean payment, boolean tracking,
                               boolean completeOrder, boolean enabled) {
        applyingRemote = true;
        binding.switchPayment.setChecked(payment);
        binding.switchTracking.setChecked(tracking);
        binding.switchCompleteOrder.setChecked(completeOrder);
        binding.switchNotification.setChecked(enabled);
        applyingRemote = false;
    }

    /** Called whenever the user flips any toggle — persists all four to the server + cache. */
    private void onToggle() {
        if (applyingRemote) return;

        boolean payment       = binding.switchPayment.isChecked();
        boolean tracking      = binding.switchTracking.isChecked();
        boolean completeOrder = binding.switchCompleteOrder.isChecked();
        boolean enabled       = binding.switchNotification.isChecked();

        cacheToPrefs(payment, tracking, completeOrder, enabled);
        viewModel.savePreferences(
                new NotificationPreferences(payment, tracking, completeOrder, enabled));
    }

    private void cacheToPrefs(boolean payment, boolean tracking,
                              boolean completeOrder, boolean enabled) {
        prefs.edit()
                .putBoolean(KEY_PAYMENT, payment)
                .putBoolean(KEY_TRACKING, tracking)
                .putBoolean(KEY_COMPLETE_ORDER, completeOrder)
                .putBoolean(KEY_NOTIFICATION, enabled)
                .apply();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
