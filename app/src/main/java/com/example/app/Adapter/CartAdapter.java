package com.example.app.Adapter;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.RelativeSizeSpan;
import android.text.style.SuperscriptSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.app.Domain.Model.Cart;
import com.example.app.R;

import java.util.List;

public class CartAdapter extends ListAdapter<Cart, CartAdapter.ViewHolder> {

    public interface CartAdapterListener {
        void onQuantityIncrease(Cart cartItem, int position);
        void onQuantityDecrease(Cart cartItem, int position);
        void onDeleteItem(Cart cartItem, int position);
        void onItemClick(Cart cartItem);
    }

    private static final DiffUtil.ItemCallback<Cart> DIFF = new DiffUtil.ItemCallback<Cart>() {
        @Override
        public boolean areItemsTheSame(@NonNull Cart o, @NonNull Cart n) {
            return o.getId() == n.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Cart o, @NonNull Cart n) {
            return o.getQuantity() == n.getQuantity()
                    && o.getId() == n.getId()
                    && strEq(o.getSize(), n.getSize())
                    && strEq(o.getColor(), n.getColor());
        }

        private boolean strEq(String a, String b) {
            if (a == null && b == null) return true;
            if (a == null || b == null) return false;
            return a.equals(b);
        }
    };

    private final CartAdapterListener listener;

    public CartAdapter(CartAdapterListener listener) {
        super(DIFF);
        this.listener = listener;
    }

    /** Drop-in replacement for old updateList(); now delegates to ListAdapter.submitList(). */
    public void updateList(List<Cart> newCartItems) {
        submitList(newCartItems != null ? newCartItems : java.util.Collections.emptyList());
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.viewholder_cart, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Cart item = getItem(position);

        holder.tvTitle.setText(item.getProduct().getTitle());

        String size = item.getSize();
        if (size != null && !size.isEmpty()) {
            holder.tvSize.setText("Size: " + size);
            holder.tvSize.setVisibility(View.VISIBLE);
        } else {
            holder.tvSize.setVisibility(View.GONE);
        }

        String color = item.getColor();
        if (color == null || color.isEmpty()) {
            java.util.ArrayList<String> productColors = item.getProduct().getColor();
            if (productColors != null && !productColors.isEmpty()) {
                color = productColors.get(0);
            }
        }
        if (color != null && !color.isEmpty()) {
            String hexColor = color.startsWith("#") ? color : "#" + color;
            try {
                int parsedColor = Color.parseColor(hexColor);
                holder.tvColorLabel.setText("Color:");
                holder.tvColorLabel.setVisibility(View.VISIBLE);
                GradientDrawable dot = new GradientDrawable();
                dot.setShape(GradientDrawable.OVAL);
                dot.setColor(parsedColor);
                dot.setStroke(2, Color.parseColor("#E0E0E0"));
                holder.vColorDot.setBackground(dot);
                holder.vColorDot.setVisibility(View.VISIBLE);
            } catch (IllegalArgumentException e) {
                holder.tvColorLabel.setText("Color: " + color);
                holder.tvColorLabel.setVisibility(View.VISIBLE);
                holder.vColorDot.setVisibility(View.GONE);
            }
        } else {
            holder.tvColorLabel.setVisibility(View.GONE);
            holder.vColorDot.setVisibility(View.GONE);
        }

        holder.tvPrice.setText(formatPrice(item.getProduct().getPrice()));
        holder.tvQuantity.setText(String.valueOf(item.getQuantity()));

        List<String> pics = item.getProduct().getPicUrl();
        String imageUrl = (!pics.isEmpty()) ? pics.get(0) : null;
        Glide.with(holder.itemView.getContext())
                .load(imageUrl)
                .placeholder(R.drawable.ic_empty_box)
                .centerCrop()
                .into(holder.sivProductImage);

        holder.tvIncrease.setOnClickListener(v ->
                listener.onQuantityIncrease(item, holder.getAdapterPosition()));
        holder.tvDecrease.setOnClickListener(v ->
                listener.onQuantityDecrease(item, holder.getAdapterPosition()));
        holder.ivDelete.setOnClickListener(v ->
                listener.onDeleteItem(item, holder.getAdapterPosition()));
        holder.itemView.setOnClickListener(v -> listener.onItemClick(item));
    }

    private static SpannableString formatPrice(double price) {
        return com.example.app.Util.PriceUtils.formatSpannable(price);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView sivProductImage, ivDelete;
        TextView tvTitle, tvSize, tvColorLabel, tvPrice, tvQuantity, tvIncrease, tvDecrease;
        View vColorDot;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            sivProductImage = itemView.findViewById(R.id.sivProductImage);
            ivDelete        = itemView.findViewById(R.id.ivDelete);
            tvTitle         = itemView.findViewById(R.id.tvTitle);
            tvSize          = itemView.findViewById(R.id.tvSize);
            tvColorLabel    = itemView.findViewById(R.id.tvColorLabel);
            vColorDot       = itemView.findViewById(R.id.vColorDot);
            tvPrice         = itemView.findViewById(R.id.tvPrice);
            tvQuantity      = itemView.findViewById(R.id.tvQuantity);
            tvIncrease      = itemView.findViewById(R.id.tvIncreaseQuantity);
            tvDecrease      = itemView.findViewById(R.id.tvDecreaseQuantity);
        }
    }
}
