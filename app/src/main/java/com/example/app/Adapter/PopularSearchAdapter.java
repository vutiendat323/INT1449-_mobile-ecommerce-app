package com.example.app.Adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.app.Domain.Model.PopularSearchItem;
import com.example.app.R;
import com.example.app.databinding.ViewholderPopularSearchItemBinding;

import java.util.List;

public class PopularSearchAdapter extends ListAdapter<PopularSearchItem, PopularSearchAdapter.Vh> {

    public interface OnItemClickListener { void onClick(String name); }

    private static final DiffUtil.ItemCallback<PopularSearchItem> DIFF =
            new DiffUtil.ItemCallback<PopularSearchItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull PopularSearchItem o, @NonNull PopularSearchItem n) {
                    return strEq(o.getName(), n.getName());
                }
                @Override
                public boolean areContentsTheSame(@NonNull PopularSearchItem o, @NonNull PopularSearchItem n) {
                    return strEq(o.getName(), n.getName())
                            && strEq(o.getSearchCount(), n.getSearchCount())
                            && strEq(o.getBadge(), n.getBadge());
                }
                private boolean strEq(String a, String b) {
                    if (a == null && b == null) return true;
                    if (a == null || b == null) return false;
                    return a.equals(b);
                }
            };

    private OnItemClickListener listener;
    private Context context;

    public PopularSearchAdapter(List<PopularSearchItem> items) {
        super(DIFF);
        if (items != null) submitList(items);
    }

    public void updateData(List<PopularSearchItem> newItems) {
        submitList(newItems);
    }

    public void setListener(OnItemClickListener listener) { this.listener = listener; }

    @NonNull @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        return new Vh(ViewholderPopularSearchItemBinding.inflate(
                LayoutInflater.from(context), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vh holder, int position) {
        PopularSearchItem item = getItem(position);
        holder.b.tvPopularName.setText(item.getName());
        holder.b.tvPopularCount.setText(localizeCount(item.getSearchCount()));

        Glide.with(context).load(item.getImageUrl())
                .placeholder(R.drawable.ic_empty_box).centerCrop()
                .into(holder.b.ivPopularThumb);

        String badge = item.getBadge();
        if (badge == null || badge.isEmpty()) {
            holder.b.tvBadge.setVisibility(View.GONE);
        } else {
            holder.b.tvBadge.setVisibility(View.VISIBLE);
            switch (badge) {
                case "Hot":
                    holder.b.tvBadge.setText(R.string.badge_hot);
                    holder.b.tvBadge.setBackgroundResource(R.drawable.bg_badge_hot);
                    holder.b.tvBadge.setTextColor(Color.parseColor("#FF4444")); break;
                case "New":
                    holder.b.tvBadge.setText(R.string.badge_new);
                    holder.b.tvBadge.setBackgroundResource(R.drawable.bg_badge_new);
                    holder.b.tvBadge.setTextColor(Color.parseColor("#FF8C00")); break;
                default:
                    holder.b.tvBadge.setText(R.string.badge_popular);
                    holder.b.tvBadge.setBackgroundResource(R.drawable.bg_badge_popular);
                    holder.b.tvBadge.setTextColor(Color.parseColor("#068251"));
            }
        }
        holder.b.getRoot().setOnClickListener(v -> {
            if (listener != null) listener.onClick(item.getName());
        });
    }

    /** Server sends an English-formatted count ("N orders" or "Trending"); localize it here. */
    private String localizeCount(String raw) {
        if (raw == null) return "";
        String trimmed = raw.trim();
        if (trimmed.equalsIgnoreCase("Trending")) {
            return context.getString(R.string.trending);
        }
        java.util.regex.Matcher m =
                java.util.regex.Pattern.compile("^(\\d+)\\s+orders?$").matcher(trimmed);
        if (m.matches()) {
            return context.getString(R.string.order_count, Integer.parseInt(m.group(1)));
        }
        return raw;
    }

    static class Vh extends RecyclerView.ViewHolder {
        final ViewholderPopularSearchItemBinding b;
        Vh(@NonNull ViewholderPopularSearchItemBinding b) { super(b.getRoot()); this.b = b; }
    }
}
