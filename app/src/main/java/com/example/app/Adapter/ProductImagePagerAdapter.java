package com.example.app.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.github.chrisbanes.photoview.PhotoView;
import com.example.app.R;

import java.util.ArrayList;
import java.util.List;

public class ProductImagePagerAdapter extends RecyclerView.Adapter<ProductImagePagerAdapter.Vh> {

    private final List<String> urls;
    private final ViewPager2 viewPager;

    public ProductImagePagerAdapter(List<String> urls, ViewPager2 viewPager) {
        this.urls = urls != null ? new ArrayList<>(urls) : new ArrayList<>();
        this.viewPager = viewPager;
    }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.viewholder_product_image_slide, parent, false);
        return new Vh(v, viewPager);
    }

    @Override
    public void onBindViewHolder(@NonNull Vh holder, int position) {
        Glide.with(holder.photo.getContext())
                .load(urls.get(position))
                .placeholder(R.drawable.ic_empty_box)
                .into(holder.photo);
    }

    @Override
    public int getItemCount() {
        return urls.size();
    }

    static class Vh extends RecyclerView.ViewHolder {
        final PhotoView photo;

        Vh(@NonNull View v, ViewPager2 vp2) {
            super(v);
            photo = v.findViewById(R.id.photoView);

            // Allow ViewPager2 to intercept horizontal swipes only when the image
            // is at its natural (1×) scale. When the user has zoomed in, let
            // PhotoView handle all touch events so panning works correctly.
            photo.setOnMatrixChangeListener(rect -> {
                float scale = photo.getScale();
                vp2.setUserInputEnabled(scale <= photo.getMinimumScale() + 0.01f);
            });
        }
    }
}
