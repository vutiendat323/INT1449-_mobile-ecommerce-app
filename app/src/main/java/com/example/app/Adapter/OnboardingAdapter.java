package com.example.app.Adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.app.R;
import com.example.app.databinding.ItemOnboardingSlideBinding;

public class OnboardingAdapter extends RecyclerView.Adapter<OnboardingAdapter.SlideViewHolder> {

    private final String[] imageUrls;

    public OnboardingAdapter(String[] imageUrls) {
        this.imageUrls = imageUrls;
    }

    @NonNull
    @Override
    public SlideViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemOnboardingSlideBinding binding = ItemOnboardingSlideBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new SlideViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull SlideViewHolder holder, int position) {
        Glide.with(holder.itemView.getContext())
                .load(imageUrls[position])
                .placeholder(R.drawable.bg_image_container)
                .error(R.drawable.bg_image_container)
                .centerCrop()
                .into(holder.binding.ivSlide);
    }

    @Override
    public int getItemCount() {
        return imageUrls.length;
    }

    static class SlideViewHolder extends RecyclerView.ViewHolder {
        final ItemOnboardingSlideBinding binding;

        SlideViewHolder(@NonNull ItemOnboardingSlideBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
