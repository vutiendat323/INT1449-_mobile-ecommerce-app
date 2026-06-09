package com.example.app.Adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.app.Domain.Model.Address;
import com.example.app.databinding.ViewholderAddressAddBinding;
import com.example.app.databinding.ViewholderAddressCardBinding;

import androidx.recyclerview.widget.DiffUtil;

import java.util.ArrayList;
import java.util.List;

public class AddressChipAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_ADDRESS = 0;
    private static final int TYPE_ADD = 1;

    public interface OnEditClick {
        void onEdit(Address address, int position);
    }

    public interface OnAddClick {
        void onAdd();
    }

    private List<Address> items = new ArrayList<>();
    private OnEditClick editListener;
    private OnAddClick addListener;

    public void setItems(List<Address> newItems) {
        List<Address> fresh = newItems != null ? new ArrayList<>(newItems) : new ArrayList<>();
        DiffUtil.DiffResult result = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override public int getOldListSize() { return items.size() + 1; }
            @Override public int getNewListSize() { return fresh.size() + 1; }
            @Override public boolean areItemsTheSame(int o, int n) {
                if (o == items.size() && n == fresh.size()) return true; // both ADD button
                if (o == items.size() || n == fresh.size()) return false;
                return items.get(o).getId() == fresh.get(n).getId();
            }
            @Override public boolean areContentsTheSame(int o, int n) {
                if (o == items.size() && n == fresh.size()) return true;
                if (o == items.size() || n == fresh.size()) return false;
                Address ao = items.get(o); Address an = fresh.get(n);
                return ao.getId() == an.getId()
                        && strEq(ao.getStreet(), an.getStreet())
                        && strEq(ao.getCity(), an.getCity());
            }
            private boolean strEq(String a, String b) {
                if (a == null && b == null) return true;
                if (a == null || b == null) return false;
                return a.equals(b);
            }
        });
        items = fresh;
        result.dispatchUpdatesTo(this);
    }

    public void setEditListener(OnEditClick listener) {
        this.editListener = listener;
    }

    public void setAddClickListener(OnAddClick listener) {
        this.addListener = listener;
    }

    @Override
    public int getItemViewType(int position) {
        return position < items.size() ? TYPE_ADDRESS : TYPE_ADD;
    }

    @Override
    public int getItemCount() {
        return items.size() + 1;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_ADDRESS) {
            return new AddressViewHolder(
                    ViewholderAddressCardBinding.inflate(inflater, parent, false));
        }
        return new AddViewHolder(
                ViewholderAddressAddBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof AddressViewHolder) {
            ((AddressViewHolder) holder).bind(items.get(position), position);
        } else {
            ((AddViewHolder) holder).bind();
        }
    }

    private class AddressViewHolder extends RecyclerView.ViewHolder {
        final ViewholderAddressCardBinding b;

        AddressViewHolder(ViewholderAddressCardBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }

        void bind(Address a, int position) {
            b.tvAddressValue.setText(buildAddressLine(a));
            b.tvContactRow.setText(buildContactLine(a));

            b.btnEdit.setOnClickListener(v -> {
                if (editListener != null) editListener.onEdit(a, position);
            });
            b.getRoot().setOnClickListener(v -> {
                if (editListener != null) editListener.onEdit(a, position);
            });
        }

        private String buildAddressLine(Address a) {
            StringBuilder sb = new StringBuilder();
            if (!isEmpty(a.getStreet())) sb.append(a.getStreet());
            if (!isEmpty(a.getCity())) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(a.getCity());
            }
            if (!isEmpty(a.getCountry())) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(a.getCountry());
            }
            return sb.length() > 0 ? sb.toString() : "—";
        }

        private String buildContactLine(Address a) {
            String phone = a.getPhone();
            return "Contact :  " + (isEmpty(phone) ? "—" : phone);
        }

        private boolean isEmpty(String s) {
            return s == null || s.trim().isEmpty();
        }
    }

    private class AddViewHolder extends RecyclerView.ViewHolder {
        final ViewholderAddressAddBinding b;

        AddViewHolder(ViewholderAddressAddBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }

        void bind() {
            b.getRoot().setOnClickListener(v -> {
                if (addListener != null) addListener.onAdd();
            });
        }
    }
}
