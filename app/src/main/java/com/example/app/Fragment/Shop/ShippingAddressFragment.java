package com.example.app.Fragment.Shop;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.appcompat.widget.PopupMenu;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.app.Adapter.AddressSelectAdapter;
import com.example.app.Domain.Model.Address;
import com.example.app.R;
import com.example.app.Util.NetworkResult;
import com.example.app.ViewModel.AddressViewModel;
import com.example.app.databinding.FragmentShippingAddressBinding;

import java.util.List;

/**
 * Shipping Address screen.
 *
 * Saved addresses are shown as a vertical single-select list. Tapping a card
 * selects it (radio); long-pressing edits it. "+ Add New Address" and editing both
 * open {@link EditAddressBottomSheet}. The sticky "Apply" button commits the selected
 * address as the account default and returns.
 */
public class ShippingAddressFragment extends Fragment {

    private FragmentShippingAddressBinding binding;
    private AddressViewModel viewModel;
    private AddressSelectAdapter adapter;

    // Held while the user is in CountryPickerFragment choosing a country for the
    // open bottom sheet (this fragment's view is destroyed during that navigation).
    private Address pendingFormState = null;
    private boolean pendingIsAdd = false;
    private boolean hasPendingCountryPick = false;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Registered in onCreate so it survives while CountryPickerFragment is on top.
        getParentFragmentManager().setFragmentResultListener(
                CountryPickerFragment.RESULT_KEY, this,
                (key, bundle) -> {
                    if (!hasPendingCountryPick || pendingFormState == null) return;
                    String country = bundle.getString(CountryPickerFragment.SELECTED_COUNTRY_KEY, "");
                    Address updated = rebuildWithCountry(pendingFormState, country);
                    hasPendingCountryPick = false;
                    // Re-open the sheet with the new country once the view is back.
                    showSheet(updated, pendingIsAdd);
                });
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentShippingAddressBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(AddressViewModel.class);

        adapter = new AddressSelectAdapter();
        binding.rvSavedAddresses.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvSavedAddresses.setAdapter(adapter);
        adapter.setSelectListener((address, position) -> { /* selection tracked in adapter */ });
        adapter.setEditListener((address, position) -> showSheet(address, false));

        setupSwipeToDelete();

        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack());

        binding.btnMore.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(requireContext(), v);
            popup.getMenu().add(0, 1, 0, getString(R.string.addr_add_new));
            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == 1) { openAddSheet(); return true; }
                return false;
            });
            popup.show();
        });

        binding.btnAddNew.setOnClickListener(v -> openAddSheet());

        binding.btnApply.setOnClickListener(v -> {
            Address selected = adapter.getSelected();
            if (selected == null) {
                Toast.makeText(requireContext(), R.string.addr_empty, Toast.LENGTH_SHORT).show();
                return;
            }
            binding.btnApply.setEnabled(false);
            viewModel.selectAddress(selected.getId());
        });

        observeViewModel();
        viewModel.loadUserAddresses();
    }

    private void openAddSheet() {
        showSheet(new Address(0, "", "", "", "", "", "", "", ""), true);
    }

    /**
     * Swipe a card left to reveal a red delete affordance; releasing past the
     * threshold asks for confirmation. ItemTouchHelper requests disallow-intercept
     * on the parent during the gesture, so horizontal swipes never reach an outer
     * ViewPager2 / NestedScrollView.
     */
    private void setupSwipeToDelete() {
        final float density = getResources().getDisplayMetrics().density;
        final float radius = 14f * density;
        final float btnWidth = 76f * density;
        final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setColor(0xFF1A1A1A);
        final Path btnPath = new Path();
        // Round only the right corners; the straight left edge tucks under the card.
        final float[] corners = {0, 0, radius, radius, radius, radius, 0, 0};
        final Drawable trash = ContextCompat.getDrawable(requireContext(), R.drawable.ic_delete_bin);
        if (trash != null) trash.setTint(0xFFFFFFFF);

        ItemTouchHelper helper = new ItemTouchHelper(
                new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv,
                                  @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public float getSwipeThreshold(@NonNull RecyclerView.ViewHolder vh) {
                return 0.35f;
            }

            @Override
            public void onSelectedChanged(@Nullable RecyclerView.ViewHolder vh, int actionState) {
                super.onSelectedChanged(vh, actionState);
                // While swiping, drop the selected (primary) border so the card reads
                // as one piece with the black delete panel.
                if (vh != null && actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
                    vh.itemView.setBackgroundResource(R.drawable.bg_btn_outline_grey);
                }
            }

            @Override
            public void clearView(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh) {
                super.clearView(rv, vh);
                // Restore the correct (selected/plain) background once the gesture ends.
                int pos = vh.getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) adapter.notifyItemChanged(pos);
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) {
                int pos = vh.getBindingAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;
                // Remove the row right away — this is what ItemTouchHelper expects after a
                // swipe, so it never leaves the card stuck open / the list frozen. If the
                // user cancels, we re-insert it at the same position.
                final Address a = adapter.removeAt(pos);
                if (a == null) return;
                final boolean[] handled = {false};
                AlertDialog dialog = new AlertDialog.Builder(requireContext())
                        .setTitle(R.string.addr_delete_title)
                        .setMessage(R.string.addr_delete_msg)
                        .setPositiveButton(R.string.addr_delete_confirm, (d, w) -> {
                            handled[0] = true;
                            viewModel.deleteAddress(a.getId());
                        })
                        .setNegativeButton(R.string.g_cancel, (d, w) -> {
                            handled[0] = true;
                            adapter.insertAt(pos, a);
                        })
                        .setOnDismissListener(d -> {
                            if (!handled[0]) adapter.insertAt(pos, a); // back / outside tap
                        })
                        .create();
                dialog.show();
            }

            @Override
            public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView rv,
                                    @NonNull RecyclerView.ViewHolder vh,
                                    float dX, float dY, int actionState, boolean isActive) {
                View item = vh.itemView;
                // Limit the reveal to a fixed-width button; the card never slides past it.
                float clamped = Math.max(dX, -btnWidth);
                if (dX < 0) {
                    float right = item.getRight();
                    float visibleLeft = right - btnWidth;
                    // Straight left edge tucked well under the card (only right corners
                    // rounded) → no white lens between the card corner and the button:
                    // they read as one connected unit.
                    RectF rect = new RectF(
                            visibleLeft - 2f * radius, item.getTop(), right, item.getBottom());
                    btnPath.reset();
                    btnPath.addRoundRect(rect, corners, Path.Direction.CW);
                    c.drawPath(btnPath, bgPaint);

                    if (trash != null) {
                        int size = (int) (22 * density);
                        int cx = (int) (right - btnWidth / 2f);
                        int cy = (item.getTop() + item.getBottom()) / 2;
                        trash.setBounds(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2);
                        trash.draw(c);
                    }
                }
                super.onChildDraw(c, rv, vh, clamped, dY, actionState, isActive);
            }
        });
        helper.attachToRecyclerView(binding.rvSavedAddresses);
    }

    /** Opens the reusable bottom sheet for add (isAdd=true) or edit. */
    private void showSheet(Address seed, boolean isAdd) {
        EditAddressBottomSheet sheet = EditAddressBottomSheet.newInstance(seed, isAdd);

        sheet.setListener(edited -> {
            pendingFormState = null;
            hasPendingCountryPick = false;
            if (isAdd || edited.getId() <= 0) {
                viewModel.saveShippingAddress(edited);
            } else {
                viewModel.updateAddress(edited);
            }
        });

        sheet.setCountryPickListener((currentFormState, currentCountry) -> {
            pendingFormState = currentFormState;
            pendingIsAdd = isAdd;
            hasPendingCountryPick = true;
            sheet.dismiss();
            Bundle args = new Bundle();
            args.putString(CountryPickerFragment.ARG_CURRENT_COUNTRY, currentCountry);
            NavHostFragment.findNavController(ShippingAddressFragment.this)
                    .navigate(R.id.action_shippingAddressFragment_to_countryPickerFragment, args);
        });

        sheet.show(getChildFragmentManager(), isAdd ? "add_address" : "edit_address");
    }

    private void observeViewModel() {
        viewModel.getAddressListData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                List<Address> list = result.getData();
                boolean hasAddresses = list != null && !list.isEmpty();
                adapter.setItems(list);
                binding.rvSavedAddresses.setVisibility(hasAddresses ? View.VISIBLE : View.GONE);
                binding.tvEmpty.setVisibility(hasAddresses ? View.GONE : View.VISIBLE);
            } else if (result instanceof NetworkResult.Error) {
                Toast.makeText(requireContext(),
                        "Could not load saved addresses: " + result.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });

        // Add result
        viewModel.getAddressData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                Toast.makeText(requireContext(), getString(R.string.toast_shipping_saved),
                        Toast.LENGTH_SHORT).show();
                viewModel.loadUserAddresses();
            } else if (result instanceof NetworkResult.Error) {
                Toast.makeText(requireContext(),
                        "Save failed: " + result.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });

        // Update result
        viewModel.getUpdateData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                viewModel.clearUpdateData();
                viewModel.loadUserAddresses();
            } else if (result instanceof NetworkResult.Error) {
                viewModel.clearUpdateData();
                Toast.makeText(requireContext(),
                        "Could not save changes: " + result.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });

        // Delete result → reload (also restores a swiped item on failure)
        viewModel.getDeleteData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                viewModel.clearDeleteData();
                viewModel.loadUserAddresses();
            } else if (result instanceof NetworkResult.Error) {
                viewModel.clearDeleteData();
                Toast.makeText(requireContext(),
                        "Delete failed: " + result.getMessage(), Toast.LENGTH_SHORT).show();
                viewModel.loadUserAddresses();
            }
        });

        // Set-default result → return to caller
        viewModel.getSetDefaultData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                viewModel.clearSetDefault();
                NavHostFragment.findNavController(ShippingAddressFragment.this).popBackStack();
            } else if (result instanceof NetworkResult.Error) {
                viewModel.clearSetDefault();
                if (binding != null) binding.btnApply.setEnabled(true);
                Toast.makeText(requireContext(),
                        "Could not select address: " + result.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getError().observe(getViewLifecycleOwner(), msg -> {
            if (msg == null || msg.isEmpty()) return;
            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
            viewModel.clearError();
        });
    }

    private Address rebuildWithCountry(Address src, String country) {
        Address updated = new Address(
                src.getId(),
                nvl(src.getAddressTitle()),
                nvl(src.getFullName()),
                nvl(src.getStreet()),
                nvl(src.getPhone()),
                nvl(src.getCity()),
                nvl(src.getState()),
                country,
                nvl(src.getPostcode())
        );
        updated.setDefault(src.isDefault());
        return updated;
    }

    private static String nvl(String s) { return s != null ? s : ""; }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
