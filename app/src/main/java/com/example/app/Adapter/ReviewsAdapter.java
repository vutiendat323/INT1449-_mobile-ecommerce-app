package com.example.app.Adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.app.databinding.ViewholderReviewItemBinding;

import java.util.List;

public class ReviewsAdapter extends ListAdapter<ReviewsAdapter.ReviewItem, ReviewsAdapter.ViewHolder> {

    public static class ReviewItem {
        public final int    rating;
        public final String text;
        public final String name;
        public final String time;

        public ReviewItem(int rating, String text, String name, String time) {
            this.rating = rating;
            this.text   = text;
            this.name   = name;
            this.time   = time;
        }
    }

    private static final DiffUtil.ItemCallback<ReviewItem> DIFF =
            new DiffUtil.ItemCallback<ReviewItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull ReviewItem o, @NonNull ReviewItem n) {
                    // Use name+time as identity (no id field)
                    return strEq(o.name, n.name) && strEq(o.time, n.time);
                }
                @Override
                public boolean areContentsTheSame(@NonNull ReviewItem o, @NonNull ReviewItem n) {
                    return o.rating == n.rating
                            && strEq(o.text, n.text)
                            && strEq(o.name, n.name)
                            && strEq(o.time, n.time);
                }
                private boolean strEq(String a, String b) {
                    if (a == null && b == null) return true;
                    if (a == null || b == null) return false;
                    return a.equals(b);
                }
            };

    public ReviewsAdapter() { super(DIFF); }

    public void setItems(List<ReviewItem> newItems) {
        submitList(newItems != null ? newItems : java.util.Collections.emptyList());
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ViewholderReviewItemBinding binding = ViewholderReviewItemBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ReviewItem item = getItem(position);
        android.widget.ImageView[] stars = {
                holder.binding.ivStar1, holder.binding.ivStar2, holder.binding.ivStar3,
                holder.binding.ivStar4, holder.binding.ivStar5
        };
        for (int i = 0; i < stars.length; i++) {
            stars[i].setAlpha(i < item.rating ? 1.0f : 0.25f);
        }
        holder.binding.tvReviewText.setText(item.text);
        holder.binding.tvReviewerName.setText(item.name);
        holder.binding.tvReviewTime.setText(item.time);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ViewholderReviewItemBinding binding;
        ViewHolder(ViewholderReviewItemBinding b) {
            super(b.getRoot());
            this.binding = b;
        }
    }
}
