package com.example.app.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.app.Domain.Model.Address;
import com.example.app.R;
import com.example.app.databinding.ViewholderAddressSelectBinding;

import java.util.ArrayList;
import java.util.List;

/**
 * Vertical single-select list of saved addresses for the Shipping Address screen.
 * Tap a card to select it (radio); long-press to edit it in the bottom sheet.
 */
public class AddressSelectAdapter extends RecyclerView.Adapter<AddressSelectAdapter.VH> {

    public interface OnSelect { void onSelect(Address address, int position); }
    public interface OnEdit   { void onEdit(Address address, int position); }

    private List<Address> items = new ArrayList<>();
    private int selectedId = -1;
    private OnSelect selectListener;
    private OnEdit editListener;

    public void setSelectListener(OnSelect l) { this.selectListener = l; }
    public void setEditListener(OnEdit l)     { this.editListener = l; }

    public void setItems(List<Address> newItems) {
        items = newItems != null ? new ArrayList<>(newItems) : new ArrayList<>();
        // Re-pick the selection if nothing chosen yet or the chosen address is gone.
        if (!containsId(selectedId) && !items.isEmpty()) {
            selectedId = items.get(0).getId();
            for (Address a : items) {
                if (a.isDefault()) { selectedId = a.getId(); break; }
            }
        }
        notifyDataSetChanged();
    }

    public Address getItem(int position) {
        return (position >= 0 && position < items.size()) ? items.get(position) : null;
    }

    /** Remove the item at {@code position} (e.g. on swipe) and return it, or null. */
    public Address removeAt(int position) {
        if (position < 0 || position >= items.size()) return null;
        Address removed = items.remove(position);
        notifyItemRemoved(position);
        return removed;
    }

    /** Re-insert a previously removed item (e.g. when the user cancels a delete). */
    public void insertAt(int position, Address address) {
        if (address == null) return;
        if (position < 0 || position > items.size()) position = items.size();
        items.add(position, address);
        notifyItemInserted(position);
    }

    private boolean containsId(int id) {
        for (Address a : items) {
            if (a.getId() == id) return true;
        }
        return false;
    }

    public void setSelectedId(int id) {
        selectedId = id;
        notifyDataSetChanged();
    }

    public Address getSelected() {
        for (Address a : items) {
            if (a.getId() == selectedId) return a;
        }
        return items.isEmpty() ? null : items.get(0);
    }

    @Override
    public int getItemCount() { return items.size(); }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ViewholderAddressSelectBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Address a = items.get(position);

        h.b.tvTitle.setText(titleOf(a));
        h.b.tvDetail.setText(detailOf(a));
        h.b.tvDefaultBadge.setVisibility(a.isDefault() ? View.VISIBLE : View.GONE);

        boolean selected = a.getId() == selectedId;
        h.b.getRoot().setBackgroundResource(selected
                ? R.drawable.bg_card_selected
                : R.drawable.bg_btn_outline_grey);

        h.b.getRoot().setOnClickListener(v -> {
            int prevId = selectedId;
            selectedId = a.getId();
            notifyItemChanged(indexOfId(prevId));
            notifyItemChanged(position);
            if (selectListener != null) selectListener.onSelect(a, position);
        });

        h.b.btnEdit.setOnClickListener(v -> {
            if (editListener != null) editListener.onEdit(a, position);
        });

        // Long-press anywhere on the card also opens edit (secondary affordance).
        h.b.getRoot().setOnLongClickListener(v -> {
            if (editListener != null) {
                editListener.onEdit(a, position);
                return true;
            }
            return false;
        });
    }

    private int indexOfId(int id) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getId() == id) return i;
        }
        return -1;
    }

    private static String titleOf(Address a) {
        if (notBlank(a.getAddressTitle())) return a.getAddressTitle().trim();
        if (notBlank(a.getCity())) return a.getCity().trim();
        if (notBlank(a.getCountry())) return a.getCountry().trim();
        return "Address";
    }

    private static String detailOf(Address a) {
        StringBuilder sb = new StringBuilder();
        append(sb, a.getStreet());
        append(sb, a.getCity());
        append(sb, a.getCountry());
        append(sb, a.getPostcode());
        String s = sb.toString();
        if (s.endsWith(", ")) s = s.substring(0, s.length() - 2);
        return s.isEmpty() ? "—" : s;
    }

    private static void append(StringBuilder sb, String v) {
        if (notBlank(v)) sb.append(v.trim()).append(", ");
    }

    private static boolean notBlank(String s) {
        return s != null && !s.trim().isEmpty();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ViewholderAddressSelectBinding b;
        VH(ViewholderAddressSelectBinding b) { super(b.getRoot()); this.b = b; }
    }
}
