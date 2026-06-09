package com.example.app.Adapter;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.AsyncListDiffer;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.app.Domain.Model.Cart;
import com.example.app.R;
import com.example.app.databinding.ViewholderBillingItemBinding;

import java.util.List;

public class BillingAdapter extends RecyclerView.Adapter<BillingAdapter.BillingViewHolder> {

    public static class BillingViewHolder extends RecyclerView.ViewHolder {
        final ViewholderBillingItemBinding binding;

        public BillingViewHolder(@NonNull ViewholderBillingItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Cart cart) {
            binding.tvProductName.setText(cart.getProduct().getTitle());
            binding.tvProductPrice.setText(com.example.app.Util.PriceUtils.format(cart.getProduct().getPrice()));
            binding.tvProductQuantity.setText(String.valueOf(cart.getQuantity()));
            binding.tvProductSize.setText(cart.getSize());

            List<String> pics = cart.getProduct().getPicUrl();
            Glide.with(itemView)
                    .load(pics.isEmpty() ? null : pics.get(0))
                    .placeholder(R.drawable.ic_empty_box)
                    .into(binding.ivProduct);

            // Set color for the CircleImageView based on the color string
            String colorStr = cart.getColor();
            int fallback = itemView.getContext().getResources().getColor(R.color.grey);
            int colorInt;
            if (colorStr == null || colorStr.isEmpty()) {
                colorInt = fallback;
            } else {
                try {
                    colorInt = Color.parseColor(colorStr);
                } catch (Exception e) {
                    colorInt = fallback;
                }
            }
            binding.civProductColor.setImageDrawable(new ColorDrawable(colorInt));
        }
    }

    private final DiffUtil.ItemCallback<Cart> diffUtil = new DiffUtil.ItemCallback<Cart>() {
        @Override
        public boolean areItemsTheSame(@NonNull Cart oldItem, @NonNull Cart newItem) {
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Cart oldItem, @NonNull Cart newItem) {
            return oldItem.equals(newItem);
        }
    };

    public final AsyncListDiffer<Cart> differ = new AsyncListDiffer<>(this, diffUtil);

    // No selection logic needed for billing products

    public BillingAdapter() {
    }

    @NonNull
    @Override
    public BillingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new BillingViewHolder(
                ViewholderBillingItemBinding.inflate(
                        LayoutInflater.from(parent.getContext()),
                        parent,
                        false
                )
        );
    }

    @Override
    public void onBindViewHolder(@NonNull BillingViewHolder holder, int position) {
        Cart cart = differ.getCurrentList().get(position);
        holder.bind(cart);
    }

    @Override
    public int getItemCount() {
        return differ.getCurrentList().size();
    }

    public void setItems(List<Cart> items) {
        differ.submitList(items);
    }
}