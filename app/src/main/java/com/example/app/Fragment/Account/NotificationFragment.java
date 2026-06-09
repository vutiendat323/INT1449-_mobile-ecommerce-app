package com.example.app.Fragment.Account;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.app.Adapter.NotificationAdapter;
import com.example.app.Data.Remote.Model.NotificationListResponse;
import com.example.app.Domain.Model.NotificationItem;
import com.example.app.UI.Activity.ShopActivity;
import com.example.app.Util.NetworkResult;
import com.example.app.ViewModel.NotificationViewModel;
import com.example.app.databinding.FragmentNotificationBinding;

public class NotificationFragment extends Fragment {

    private FragmentNotificationBinding binding;
    private NotificationViewModel viewModel;
    private NotificationAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentNotificationBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(NotificationViewModel.class);

        adapter = new NotificationAdapter();
        binding.rvNotifications.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvNotifications.setAdapter(adapter);

        // Tapping an item (or its action link) marks it read and routes to the
        // matching screen (Home feed / product browse / Orders).
        adapter.setActionListener(this::onNotificationClicked);

        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack());

        binding.btnMarkAllRead.setOnClickListener(v -> {
            viewModel.markAllRead();
            adapter.markAllRead();
        });

        observeViewModel();
        viewModel.load();
    }

    /**
     * Marks the tapped notification read and navigates to the relevant screen.
     * Routing is driven by the notification's {@code action_link} first, then
     * falls back to its {@code type} (e.g. order/shipping → Orders).
     */
    private void onNotificationClicked(NotificationItem item) {
        viewModel.markRead(item.getId());

        NavController nav = NavHostFragment.findNavController(this);
        ShopActivity shop = (getActivity() instanceof ShopActivity)
                ? (ShopActivity) getActivity() : null;

        String link = item.getActionLink() == null ? "" : item.getActionLink().trim().toLowerCase();
        String type = item.getType() == null ? "" : item.getType();

        // Leave the notifications screen before switching tabs.
        nav.popBackStack();
        if (shop == null) return;

        if (link.startsWith("orders")
                || "ORDER".equals(type) || "SHIPPING".equals(type) || "DELIVERED".equals(type)) {
            shop.openOrders();
        } else if (link.startsWith("search")) {
            shop.openNewArrivals();
        } else {
            // "home" or anything unmapped → back to the Home feed.
            shop.navigateToHomeTab();
        }
    }

    private void observeViewModel() {
        viewModel.getListData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Loading) {
                // Keep list visible with old data while refreshing — no spinner needed
                return;
            }

            if (result instanceof NetworkResult.Success) {
                NotificationListResponse data =
                        ((NetworkResult.Success<NotificationListResponse>) result).getData();
                if (data == null || data.getItems() == null || data.getItems().isEmpty()) {
                    showEmpty();
                } else {
                    showList(data);
                }
            } else if (result instanceof NetworkResult.Error) {
                showEmpty();
                Toast.makeText(requireContext(),
                        result.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showList(NotificationListResponse data) {
        binding.rvNotifications.setVisibility(View.VISIBLE);
        binding.emptyState.setVisibility(View.GONE);

        int unread = data.getUnreadCount();
        binding.tvSectionHeader.setText(
                unread > 0 ? "Recent (" + unread + " unread)" : "Recent");

        adapter.setFromResponse(data.getItems());
    }

    private void showEmpty() {
        binding.rvNotifications.setVisibility(View.GONE);
        binding.emptyState.setVisibility(View.VISIBLE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
