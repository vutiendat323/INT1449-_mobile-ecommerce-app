package com.example.app.Adapter;

import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.AsyncListDiffer;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.example.app.Domain.Model.Address;
import com.example.app.R;
import com.example.app.databinding.ViewholderAddressBinding;

import java.util.Objects;
import java.util.function.Consumer;

public class AddressAdapter extends RecyclerView.Adapter<AddressAdapter.AddressViewHolder> {

    public static class AddressViewHolder extends RecyclerView.ViewHolder {
        final ViewholderAddressBinding binding;

        public AddressViewHolder(@NonNull ViewholderAddressBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Address address, boolean isSelected) {
            binding.btnAddress.setText(address.getAddressTitle());
            if (isSelected) {
                binding.btnAddress.setBackground(new ColorDrawable(itemView.getContext().getResources().getColor(R.color.g_blue)));
            } else {
                binding.btnAddress.setBackground(new ColorDrawable(itemView.getContext().getResources().getColor(R.color.g_white)));
            }
        }
    }

    private final DiffUtil.ItemCallback<Address> diffUtil = new DiffUtil.ItemCallback<Address>() {
        @Override
        public boolean areItemsTheSame(@NonNull Address oldItem, @NonNull Address newItem) {
            return Objects.equals(oldItem.getAddressTitle(), newItem.getAddressTitle()) &&
                   Objects.equals(oldItem.getFullName(), newItem.getFullName());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Address oldItem, @NonNull Address newItem) {
            return oldItem.equals(newItem);
        }
    };

    public final AsyncListDiffer<Address> differ = new AsyncListDiffer<>(this, diffUtil);

    private int selectedAddress = -1;

    public Consumer<Address> onClick;

    public AddressAdapter() {
        differ.addListListener((previousList, currentList) -> {
            if (selectedAddress != -1 && selectedAddress < previousList.size()) {
                // If the selected item's position is still valid in the previous list,
                // notify a change to deselect it if it's no longer at that position
                // or if it was removed.
                notifyItemChanged(selectedAddress);
            }
            // Reset selectedAddress as the list has changed, selections might not be valid
            selectedAddress = -1;
        });
    }

    @NonNull
    @Override
    public AddressViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new AddressViewHolder(
                ViewholderAddressBinding.inflate(
                        LayoutInflater.from(parent.getContext()),
                        parent,
                        false
                )
        );
    }

    @Override
    public void onBindViewHolder(@NonNull AddressViewHolder holder, int position) {
        Address address = differ.getCurrentList().get(position);
        holder.bind(address, selectedAddress == position);

        holder.binding.btnAddress.setOnClickListener(v -> {
            if (selectedAddress >= 0 && selectedAddress != holder.getAdapterPosition()) {
                notifyItemChanged(selectedAddress); // Deselect previous
            }
            selectedAddress = holder.getAdapterPosition(); // Select new
            notifyItemChanged(selectedAddress); // Update new selection
            if (onClick != null) {
                onClick.accept(address);
            }
        });
    }

    @Override
    public int getItemCount() {
        return differ.getCurrentList().size();
    }
}