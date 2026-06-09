package com.example.app.Adapter;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.RelativeSizeSpan;
import android.text.style.SuperscriptSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.app.Domain.Model.Cart;
import com.example.app.Domain.Model.Order;
import com.example.app.Domain.Model.Status;
import com.example.app.R;
import com.example.app.databinding.ViewholderOrdersBinding;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class OrdersAdapter extends ListAdapter<Order, OrdersAdapter.ViewHolder> {

    public interface OnCardClick   { void onCard(Order order); }
    public interface OnTrackClick  { void onTrack(Order order); }
    public interface OnReviewClick { void onReview(Order order); }

    private static final DiffUtil.ItemCallback<Order> DIFF = new DiffUtil.ItemCallback<Order>() {
        @Override
        public boolean areItemsTheSame(@NonNull Order o, @NonNull Order n) {
            return o.getOrderId() == n.getOrderId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Order o, @NonNull Order n) {
            return o.getOrderId() == n.getOrderId()
                    && strEq(o.getOrderStatus(), n.getOrderStatus())
                    && Float.compare(o.getTotalPrice(), n.getTotalPrice()) == 0
                    && Float.compare(o.getMyRating(), n.getMyRating()) == 0;
        }

        private boolean strEq(String a, String b) {
            if (a == null && b == null) return true;
            if (a == null || b == null) return false;
            return a.equals(b);
        }
    };

    private OnCardClick cardListener;
    private OnTrackClick trackListener;
    private OnReviewClick reviewListener;
    private boolean showTrackButton = true;

    // orderId → rating; present = already reviewed in this session
    private final Map<Long, Float> reviewedOrders = new HashMap<>();

    public OrdersAdapter() { super(DIFF); }

    public void setItems(List<Order> newItems) {
        submitList(newItems != null ? newItems : java.util.Collections.emptyList());
    }

    public void setCardListener(OnCardClick l)   { this.cardListener = l; }
    public void setTrackListener(OnTrackClick l)  { this.trackListener = l; }
    public void setReviewListener(OnReviewClick l){ this.reviewListener = l; }

    public void setShowTrackButton(boolean show) {
        if (this.showTrackButton == show) return;
        this.showTrackButton = show;
        notifyItemRangeChanged(0, getItemCount());
    }

    public void markReviewed(long orderId, float rating) {
        reviewedOrders.put(orderId, rating);
        // Notify only the changed item
        List<Order> current = getCurrentList();
        for (int i = 0; i < current.size(); i++) {
            if (current.get(i).getOrderId() == orderId) {
                notifyItemChanged(i);
                break;
            }
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ViewholderOrdersBinding binding = ViewholderOrdersBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Order order = getItem(position);
        Context ctx = holder.itemView.getContext();

        List<Cart> products = order.getProducts();
        if (products != null && !products.isEmpty()) {
            Cart first = products.get(0);
            if (first.getProduct() != null) {
                holder.binding.tvProductName.setText(first.getProduct().getTitle());
                List<String> pics = first.getProduct().getPicUrl();
                if (!pics.isEmpty()) {
                    Glide.with(ctx)
                            .load(pics.get(0))
                            .placeholder(R.drawable.ic_empty_box)
                            .centerCrop()
                            .into(holder.binding.ivProduct);
                }
            }
            String size = first.getSize();
            if (size != null && !size.isEmpty()) {
                holder.binding.tvSize.setText("Size: " + size);
                holder.binding.tvSize.setVisibility(View.VISIBLE);
            } else {
                holder.binding.tvSize.setVisibility(View.GONE);
            }
            bindColorDot(first.getColor(), holder.binding.tvColorLabel, holder.binding.vColorDot);
        }

        holder.binding.tvPrice.setText(formatPrice(order.getTotalPrice()));

        boolean isDelivered = Status.Delivered.toString().equals(order.getOrderStatus());
        holder.binding.tvStatusBadge.setText(badgeText(order.getOrderStatus()));
        if (isDelivered) {
            holder.binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_completed);
            holder.binding.tvStatusBadge.setTextColor(Color.parseColor("#4CAF50"));
        } else {
            holder.binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_neutral);
            holder.binding.tvStatusBadge.setTextColor(Color.parseColor("#6B6B6B"));
        }

        holder.itemView.setOnClickListener(v -> {
            if (cardListener != null) cardListener.onCard(order);
        });

        boolean showReview = !showTrackButton && isDelivered;
        Float sessionRating = reviewedOrders.get(order.getOrderId());
        float apiRating = order.getMyRating();
        boolean hasRating = sessionRating != null || apiRating > 0f;
        float displayRating = sessionRating != null ? sessionRating : apiRating;

        holder.binding.btnTrackOrder.setVisibility(showTrackButton ? View.VISIBLE : View.GONE);
        holder.binding.btnLeaveReview.setVisibility(
                showReview && !hasRating ? View.VISIBLE : View.GONE);
        holder.binding.llRatingDisplay.setVisibility(
                showReview && hasRating ? View.VISIBLE : View.GONE);

        if (showTrackButton) {
            holder.binding.btnTrackOrder.setOnClickListener(v -> {
                if (trackListener != null) trackListener.onTrack(order);
            });
        }
        if (showReview) {
            if (hasRating) {
                holder.binding.tvRating.setText(
                        String.format(Locale.US, "%.1f/5", displayRating));
            } else {
                holder.binding.btnLeaveReview.setOnClickListener(v -> {
                    if (reviewListener != null) reviewListener.onReview(order);
                });
            }
        }
    }

    private static String badgeText(String statusStr) {
        Status s = Status.fromString(statusStr);
        switch (s) {
            case Ordered:   return "Placed";
            case Confirmed: return "Packed";
            case Shipped:   return "In Transit";
            case Delivered: return "Completed";
            case Canceled:  return "Cancelled";
            default:        return "Returned";
        }
    }

    private static void bindColorDot(String color, android.widget.TextView tvLabel, View vDot) {
        if (color == null || color.isEmpty()) {
            tvLabel.setVisibility(View.GONE);
            vDot.setVisibility(View.GONE);
            return;
        }
        String hex = color.startsWith("#") ? color : "#" + color;
        try {
            int parsed = Color.parseColor(hex);
            tvLabel.setText("Color :");
            tvLabel.setVisibility(View.VISIBLE);
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(parsed);
            dot.setStroke(2, Color.parseColor("#E0E0E0"));
            vDot.setBackground(dot);
            vDot.setVisibility(View.VISIBLE);
        } catch (IllegalArgumentException e) {
            tvLabel.setText("Color: " + color);
            tvLabel.setVisibility(View.VISIBLE);
            vDot.setVisibility(View.GONE);
        }
    }

    private static SpannableString formatPrice(float price) {
        return com.example.app.Util.PriceUtils.formatSpannable(price);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ViewholderOrdersBinding binding;
        ViewHolder(ViewholderOrdersBinding b) {
            super(b.getRoot());
            this.binding = b;
        }
    }
}
