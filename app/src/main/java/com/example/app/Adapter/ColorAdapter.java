package com.example.app.Adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.app.databinding.ViewholderColorBinding;

import java.util.ArrayList;

public class ColorAdapter extends RecyclerView.Adapter<ColorAdapter.Viewholder> {
    private ArrayList<String> items;
    private Context context;
    private int selectedPosition = -1;
    private int lastSelectedPosition = -1;
    private OnColorSelectedListener listener;

    public interface OnColorSelectedListener {
        void onColorClick(String color);
    }

    public ColorAdapter(ArrayList<String> items) {
        this.items = items;
    }

    public ColorAdapter(ArrayList<String> items, OnColorSelectedListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Viewholder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        return new Viewholder(ViewholderColorBinding.inflate(
                LayoutInflater.from(context), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Viewholder holder, @SuppressLint("RecyclerView") int position) {
        int colorValue;
        try {
            colorValue = Color.parseColor(items.get(position));
        } catch (IllegalArgumentException e) {
            colorValue = Color.GRAY;
        }

        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(colorValue);
        holder.binding.vColorDot.setBackground(circle);

        boolean isSelected = selectedPosition == position;
        holder.binding.ivCheck.setVisibility(isSelected ? View.VISIBLE : View.GONE);
        holder.binding.vSelectionRing.setVisibility(isSelected ? View.VISIBLE : View.GONE);

        holder.binding.getRoot().setOnClickListener(v -> {
            int currentPos = holder.getBindingAdapterPosition();
            if (currentPos == RecyclerView.NO_POSITION) return;
            lastSelectedPosition = selectedPosition;
            selectedPosition = currentPos;
            notifyItemChanged(lastSelectedPosition);
            notifyItemChanged(currentPos);
            if (listener != null) listener.onColorClick(items.get(currentPos));
        });
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    public class Viewholder extends RecyclerView.ViewHolder {
        ViewholderColorBinding binding;

        public Viewholder(ViewholderColorBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
