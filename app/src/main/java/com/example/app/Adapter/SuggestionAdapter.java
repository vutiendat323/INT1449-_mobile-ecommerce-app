package com.example.app.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.app.Data.Remote.Model.SuggestionItemResponse;
import com.example.app.R;
import com.example.app.databinding.ViewholderSuggestionItemBinding;

import java.util.List;
import java.util.Locale;

public class SuggestionAdapter extends ListAdapter<SuggestionItemResponse, SuggestionAdapter.ViewHolder> {

    public interface OnSuggestionClick { void onSuggestion(SuggestionItemResponse item); }

    private static final DiffUtil.ItemCallback<SuggestionItemResponse> DIFF =
            new DiffUtil.ItemCallback<SuggestionItemResponse>() {
                @Override
                public boolean areItemsTheSame(@NonNull SuggestionItemResponse o,
                                               @NonNull SuggestionItemResponse n) {
                    return o.getId() == n.getId();
                }
                @Override
                public boolean areContentsTheSame(@NonNull SuggestionItemResponse o,
                                                  @NonNull SuggestionItemResponse n) {
                    return o.getId() == n.getId()
                            && Float.compare(o.getPrice(), n.getPrice()) == 0;
                }
            };

    private OnSuggestionClick listener;

    public SuggestionAdapter() { super(DIFF); }

    public void setItems(List<SuggestionItemResponse> newItems) {
        submitList(newItems != null ? newItems : java.util.Collections.emptyList());
    }

    public void setListener(OnSuggestionClick l) { this.listener = l; }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ViewholderSuggestionItemBinding b = ViewholderSuggestionItemBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(b);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SuggestionItemResponse item = getItem(position);

        holder.b.tvProductName.setText(item.getTitle());
        holder.b.tvPrice.setText(formatPrice(item.getPrice()));

        Float oldPrice = item.getOldPrice();
        if (oldPrice != null && oldPrice > item.getPrice()) {
            int pct = Math.round((1f - item.getPrice() / oldPrice) * 100);
            holder.b.tvDiscount.setText(String.format(Locale.US, "-%d%%", pct));
            holder.b.tvDiscount.setVisibility(View.VISIBLE);
        } else {
            holder.b.tvDiscount.setVisibility(View.GONE);
        }

        Glide.with(holder.itemView.getContext())
                .load(item.getImageUrl())
                .placeholder(R.drawable.ic_empty_box)
                .centerCrop()
                .into(holder.b.ivProductThumb);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onSuggestion(item);
        });
    }

    private static String formatPrice(float price) {
        return com.example.app.Util.PriceUtils.format(price);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ViewholderSuggestionItemBinding b;
        ViewHolder(ViewholderSuggestionItemBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
