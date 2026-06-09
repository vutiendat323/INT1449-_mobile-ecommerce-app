package com.example.app.Adapter;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.app.Domain.Model.Category;
import com.example.app.Fragment.Shop.CategoryListener;
import com.example.app.R;
import com.example.app.databinding.ViewholderCategoryBinding;

import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {
    Context context;
    private final List<Category> items;
    private int selectedPosition = -1;
    private int lastSelectedPosition = -1;
    private CategoryListener listener;

    public void setListener(CategoryListener listener) {
        this.listener = listener;
    }

    public CategoryAdapter(List<Category> items, CategoryListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public CategoryAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        ViewholderCategoryBinding binding = ViewholderCategoryBinding.inflate(
                LayoutInflater.from(context), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryAdapter.ViewHolder holder, int position) {
        holder.binding.tvTitle.setText(items.get(position).getTitle());

        holder.binding.getRoot().setOnClickListener(v -> {
            lastSelectedPosition = selectedPosition;
            selectedPosition = holder.getAdapterPosition();

            notifyItemChanged(lastSelectedPosition);
            notifyItemChanged(selectedPosition);

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (listener != null) {
                    listener.onClickToListOfItem(items.get(position));
                }
            }, 500);
        });

        if (selectedPosition == position) {
            holder.binding.tvTitle.setBackgroundResource(R.drawable.bg_solid_green_rounded_100dp_stroke_grey);
            holder.binding.tvTitle.setTextColor(context.getResources().getColor(R.color.white));
        } else {
            holder.binding.tvTitle.setBackgroundResource(R.drawable.bg_white_rounded_50dp_stroke_grey);
            holder.binding.tvTitle.setTextColor(context.getResources().getColor(R.color.black));
        }
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        ViewholderCategoryBinding binding;

        public ViewHolder(ViewholderCategoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
