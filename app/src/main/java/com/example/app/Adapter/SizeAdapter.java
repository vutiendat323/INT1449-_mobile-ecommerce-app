package com.example.app.Adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.app.R;
import com.example.app.databinding.ViewholderSizeBinding;

import java.util.ArrayList;

public class SizeAdapter extends RecyclerView.Adapter<SizeAdapter.Viewholder> {
    ArrayList<String> items;
    Context context;
    int selectedPosition = -1;
    int lastSelectedPosition = -1;

    private OnSizeSelectedListener listener;

    public interface OnSizeSelectedListener {
        void onSizeClick(String size);
    }

    public SizeAdapter(ArrayList<String> items) {
        this.items = items;
    }

    public SizeAdapter(ArrayList<String> items, OnSizeSelectedListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public SizeAdapter.Viewholder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        ViewholderSizeBinding binding = ViewholderSizeBinding.inflate(
                LayoutInflater.from(context), parent, false);
        return new SizeAdapter.Viewholder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull SizeAdapter.Viewholder holder, int position) {
        holder.binding.tvSize.setText(items.get(position));

        holder.binding.getRoot().setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                lastSelectedPosition = selectedPosition;
                selectedPosition = holder.getAdapterPosition();

                notifyItemChanged(lastSelectedPosition);
                notifyItemChanged(selectedPosition);

                if (listener != null) {
                    listener.onSizeClick(items.get(selectedPosition));
                }
            }
        });

        if (selectedPosition == holder.getAdapterPosition()) {
            holder.binding.clSize.setBackgroundResource(R.drawable.bg_size_pill_selected);
            holder.binding.tvSize.setTextColor(0xFFFFFFFF);
        } else {
            holder.binding.clSize.setBackgroundResource(R.drawable.bg_size_pill_unselected);
            holder.binding.tvSize.setTextColor(0xFF1A1A1A);
        }
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    public class Viewholder extends RecyclerView.ViewHolder {
        ViewholderSizeBinding binding;

        public Viewholder(ViewholderSizeBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
