package com.example.app.Adapter;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.app.Domain.Model.Cart;
import com.example.app.databinding.ViewholderPaymentProductBinding;

import java.util.List;

public class PaymentProductAdapter extends RecyclerView.Adapter<PaymentProductAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(Cart item);
    }

    private final List<Cart> items;
    private OnItemClickListener onItemClickListener;

    public PaymentProductAdapter(List<Cart> items) {
        this.items = items;
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.onItemClickListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ViewholderPaymentProductBinding binding = ViewholderPaymentProductBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Cart item = items.get(position);
        holder.binding.tvProductName.setText(item.getProduct().getTitle());

        String size = item.getSize();
        if (size != null && !size.isEmpty()) {
            holder.binding.tvProductSize.setText("Size: " + size);
            holder.binding.tvProductSize.setVisibility(View.VISIBLE);
        } else {
            holder.binding.tvProductSize.setVisibility(View.GONE);
        }

        String color = item.getColor();
        if (color != null && !color.isEmpty()) {
            String hex = color.startsWith("#") ? color : "#" + color;
            try {
                int parsed = Color.parseColor(hex);
                holder.binding.tvColorLabel.setText("Color :");
                GradientDrawable dot = new GradientDrawable();
                dot.setShape(GradientDrawable.OVAL);
                dot.setColor(parsed);
                dot.setStroke(2, Color.parseColor("#E0E0E0"));
                holder.binding.vColorDot.setBackground(dot);
                holder.binding.vColorDot.setVisibility(View.VISIBLE);
            } catch (IllegalArgumentException e) {
                holder.binding.tvColorLabel.setText("Color: " + color);
                holder.binding.vColorDot.setVisibility(View.GONE);
            }
            holder.binding.tvColorLabel.setVisibility(View.VISIBLE);
        } else {
            holder.binding.tvColorLabel.setVisibility(View.GONE);
            holder.binding.vColorDot.setVisibility(View.GONE);
        }

        double price = item.getProduct().getPrice() * item.getQuantity();
        holder.binding.tvProductPrice.setText(com.example.app.Util.PriceUtils.format(price));

        List<String> pics = item.getProduct().getPicUrl();
        if (pics != null && !pics.isEmpty()) {
            Glide.with(holder.itemView)
                    .load(pics.get(0))
                    .into(holder.binding.sivProductImage);
        }

        holder.itemView.setOnClickListener(v -> {
            if (onItemClickListener != null) onItemClickListener.onItemClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ViewholderPaymentProductBinding binding;
        ViewHolder(ViewholderPaymentProductBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
