package com.example.app.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.app.Domain.Model.Address;
import com.example.app.R;
import com.example.app.databinding.ViewholderAddressLocationBinding;

import java.util.List;

/**
 * Lists saved Address objects for the Payment edit-address picker.
 */
public class LocationAdapter extends ListAdapter<Address, LocationAdapter.ViewHolder> {

    public interface OnAddressClick  { void onClick(Address address, int position); }
    public interface OnAddressDelete { void onDelete(Address address, int position); }

    private static final DiffUtil.ItemCallback<Address> DIFF = new DiffUtil.ItemCallback<Address>() {
        @Override
        public boolean areItemsTheSame(@NonNull Address o, @NonNull Address n) {
            return o.getId() == n.getId();
        }
        @Override
        public boolean areContentsTheSame(@NonNull Address o, @NonNull Address n) {
            return o.getId() == n.getId()
                    && o.isDefault() == n.isDefault()
                    && strEq(o.getCity(), n.getCity())
                    && strEq(o.getStreet(), n.getStreet());
        }
        private boolean strEq(String a, String b) {
            if (a == null && b == null) return true;
            if (a == null || b == null) return false;
            return a.equals(b);
        }
    };

    private int selectedIndex = -1;
    private OnAddressClick listener;
    private OnAddressDelete deleteListener;

    public LocationAdapter() { super(DIFF); }

    public void setItems(List<Address> newItems) {
        if (newItems != null && selectedIndex >= newItems.size()) {
            selectedIndex = newItems.isEmpty() ? -1 : 0;
        }
        submitList(newItems != null ? newItems : java.util.Collections.emptyList());
    }

    public void updateItemAt(int index, Address address) {
        // Force a full re-submit so DiffUtil picks up the change
        List<Address> copy = new java.util.ArrayList<>(getCurrentList());
        if (index >= 0 && index < copy.size()) {
            copy.set(index, address);
            submitList(copy);
        }
    }

    public void setListener(OnAddressClick listener)         { this.listener = listener; }
    public void setDeleteListener(OnAddressDelete listener)  {
        this.deleteListener = listener;
        notifyItemRangeChanged(0, getItemCount()); // show/hide delete button
    }

    public Address getSelected() {
        List<Address> list = getCurrentList();
        if (selectedIndex < 0 || selectedIndex >= list.size()) return null;
        return list.get(selectedIndex);
    }

    public void setSelected(int index) {
        int previous = selectedIndex;
        selectedIndex = index;
        if (previous >= 0) notifyItemChanged(previous);
        if (index >= 0)    notifyItemChanged(index);
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ViewholderAddressLocationBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Address a = getItem(position);
        holder.binding.tvLocationName.setText(titleOf(a));
        holder.binding.tvDefaultBadge.setVisibility(a.isDefault() ? View.VISIBLE : View.GONE);
        holder.binding.tvLocationSubtitle.setText(subtitleOf(a));

        holder.binding.getRoot().setBackgroundResource(
                position == selectedIndex
                        ? R.drawable.bg_location_chip_selected_outline
                        : R.drawable.bg_location_chip_unselected);

        holder.binding.getRoot().setOnClickListener(v -> {
            setSelected(position);
            if (listener != null) listener.onClick(a, position);
        });

        holder.binding.btnDeleteAddress.setVisibility(
                deleteListener != null ? View.VISIBLE : View.GONE);
        holder.binding.btnDeleteAddress.setOnClickListener(v -> {
            if (deleteListener != null) deleteListener.onDelete(a, position);
        });
    }

    private static String titleOf(Address a) {
        String city = a.getCity();
        if (city != null && !city.trim().isEmpty()) return city;
        String title = a.getAddressTitle();
        return (title != null && !title.trim().isEmpty()) ? title : "Saved address";
    }

    private static String subtitleOf(Address a) {
        StringBuilder sb = new StringBuilder();
        append(sb, a.getStreet());
        append(sb, a.getCountry());
        append(sb, a.getState());
        append(sb, a.getPostcode());
        String s = sb.toString();
        if (s.endsWith(", ")) s = s.substring(0, s.length() - 2);
        return s.isEmpty() ? "Tap to select" : s;
    }

    private static void append(StringBuilder sb, String v) {
        if (v != null && !v.trim().isEmpty()) sb.append(v.trim()).append(", ");
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ViewholderAddressLocationBinding binding;
        ViewHolder(ViewholderAddressLocationBinding b) {
            super(b.getRoot());
            this.binding = b;
        }
    }
}
