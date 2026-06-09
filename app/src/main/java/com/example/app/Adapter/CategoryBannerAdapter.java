package com.example.app.Adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.app.Domain.Model.Product;
import com.example.app.R;

import java.util.List;

public class CategoryBannerAdapter extends RecyclerView.Adapter<CategoryBannerAdapter.BannerViewHolder> {

    private final List<Product> products;
    private final String categoryTitle;

    public CategoryBannerAdapter(List<Product> products, String categoryTitle) {
        this.products = products;
        this.categoryTitle = categoryTitle;
    }

    @NonNull
    @Override
    public BannerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_banner_slide, parent, false);
        return new BannerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BannerViewHolder holder, int position) {
        Product product = products.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvTitle.setText("Special offers for " + categoryTitle);
        holder.tvSub.setText("By " + product.getSeller());

        if (product.getPicUrl() != null && !product.getPicUrl().isEmpty()) {
            Glide.with(ctx)
                    .load(product.getPicUrl().get(0))
                    .placeholder(R.drawable.bg_light_grey_rounded_10dp)
                    .into(holder.ivImage);
        }
    }

    @Override
    public int getItemCount() {
        return products.size();
    }

    static class BannerViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTitle;
        final TextView tvSub;
        final ImageView ivImage;

        BannerViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvBannerTitle);
            tvSub   = itemView.findViewById(R.id.tvBannerSub);
            ivImage = itemView.findViewById(R.id.ivBannerImage);
        }
    }
}
