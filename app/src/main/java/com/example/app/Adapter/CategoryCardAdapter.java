package com.example.app.Adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.app.Domain.Model.Category;
import com.example.app.Fragment.Shop.CategoryListener;
import com.example.app.databinding.ViewholderCategoryCardBinding;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CategoryCardAdapter extends RecyclerView.Adapter<CategoryCardAdapter.ViewHolder> {

    private final List<Category> categories;
    private final CategoryListener listener;
    private Context context;

    private static final Map<String, String> DEMO_IMAGES;
    static {
        DEMO_IMAGES = new HashMap<>();
        DEMO_IMAGES.put("Shoes",       "https://images.pexels.com/photos/2529148/pexels-photo-2529148.jpeg?auto=compress&cs=tinysrgb&w=600");
        DEMO_IMAGES.put("Clothing",    "https://images.pexels.com/photos/1536619/pexels-photo-1536619.jpeg?auto=compress&cs=tinysrgb&w=600");
        DEMO_IMAGES.put("Accessories", "https://images.pexels.com/photos/190819/pexels-photo-190819.jpeg?auto=compress&cs=tinysrgb&w=600");
        DEMO_IMAGES.put("Electronics", "https://images.pexels.com/photos/3394650/pexels-photo-3394650.jpeg?auto=compress&cs=tinysrgb&w=600");
    }

    public CategoryCardAdapter(List<Category> categories, CategoryListener listener) {
        this.categories = categories;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        ViewholderCategoryCardBinding binding = ViewholderCategoryCardBinding.inflate(
                LayoutInflater.from(context), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Category category = categories.get(position);

        String demoUrl = DEMO_IMAGES.get(category.getTitle());
        String primaryUrl = (demoUrl != null && !demoUrl.isEmpty()) ? demoUrl : category.getImage();

        Glide.with(context)
                .load(primaryUrl)
                .placeholder(android.R.color.darker_gray)
                .error(android.R.color.darker_gray)
                .centerCrop()
                .into(holder.binding.sivCategoryImage);

        // Real product count from the backend (categories endpoint), not a fake map.
        String productCount = context.getString(
                com.example.app.R.string.product_count,
                String.valueOf(category.getProductCount()));

        boolean isEven = (position % 2 == 0);

        if (isEven) {
            holder.binding.wrapperLeft.setVisibility(View.VISIBLE);
            holder.binding.wrapperRight.setVisibility(View.GONE);
            holder.binding.tvCategoryNameLeft.setText(category.getTitle());
            holder.binding.tvProductCountLeft.setText(productCount);
        } else {
            holder.binding.wrapperRight.setVisibility(View.VISIBLE);
            holder.binding.wrapperLeft.setVisibility(View.GONE);
            holder.binding.tvCategoryNameRight.setText(category.getTitle());
            holder.binding.tvProductCountRight.setText(productCount);
        }

        holder.binding.getRoot().setOnClickListener(v -> {
            if (listener != null) {
                listener.onClickToListOfItem(category);
            }
        });
    }

    @Override
    public int getItemCount() {
        return categories != null ? categories.size() : 0;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ViewholderCategoryCardBinding binding;

        public ViewHolder(ViewholderCategoryCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
