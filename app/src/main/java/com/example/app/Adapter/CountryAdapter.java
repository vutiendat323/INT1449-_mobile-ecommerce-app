package com.example.app.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.app.databinding.ViewholderCountryBinding;

import java.util.List;

public class CountryAdapter extends RecyclerView.Adapter<CountryAdapter.ViewHolder> {

    public interface OnCountryClick {
        void onClick(String countryName);
    }

    private final List<String> countries;
    private String selectedName;
    private OnCountryClick listener;

    public CountryAdapter(List<String> countries, String selectedName) {
        this.countries = countries;
        this.selectedName = selectedName;
    }

    public void setListener(OnCountryClick listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ViewholderCountryBinding binding = ViewholderCountryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String name = countries.get(position);
        holder.binding.tvCountryName.setText(name);
        boolean isSelected = name.equals(selectedName);
        holder.binding.ivCheck.setVisibility(isSelected ? View.VISIBLE : View.GONE);

        holder.binding.getRoot().setOnClickListener(v -> {
            if (listener != null) listener.onClick(name);
        });
    }

    @Override
    public int getItemCount() {
        return countries != null ? countries.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ViewholderCountryBinding binding;
        ViewHolder(ViewholderCountryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
