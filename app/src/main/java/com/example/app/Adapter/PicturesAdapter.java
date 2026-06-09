package com.example.app.Adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.app.databinding.ViewholderPiclistBinding;

import java.util.List;

public class PicturesAdapter extends RecyclerView.Adapter<PicturesAdapter.Viewholder> {

    private List<String> items;
    private ImageView picMain;
    private Context context;

    public PicturesAdapter(List<String> items, ImageView picMain) {
        this.items = items;
        this.picMain = picMain;
    }

    @NonNull
    @Override
    public PicturesAdapter.Viewholder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        ViewholderPiclistBinding binding = ViewholderPiclistBinding.inflate(
                LayoutInflater.from(context), parent, false);
        return new PicturesAdapter.Viewholder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull PicturesAdapter.Viewholder holder, int position) {
        Glide.with(holder.itemView.getContext())
                .load(items.get(position))
                .into(holder.binding.sivImage);

        holder.itemView.setOnClickListener(v -> {
            Glide.with(holder.itemView.getContext())
                    .load(items.get(position))
                    .into(picMain);
        });
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    public class Viewholder extends RecyclerView.ViewHolder {
        ViewholderPiclistBinding binding;

        public Viewholder(ViewholderPiclistBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
