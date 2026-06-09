package com.example.app.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.app.Domain.Model.Language;
import com.example.app.R;
import com.example.app.databinding.ViewholderLanguageBinding;

import java.util.List;

public class LanguageAdapter extends RecyclerView.Adapter<LanguageAdapter.ViewHolder> {

    public interface OnLanguageSelectedListener {
        void onLanguageSelected(Language language);
    }

    private final List<Language> languages;
    private String selectedCode;
    private final OnLanguageSelectedListener listener;

    public LanguageAdapter(List<Language> languages, String selectedCode, OnLanguageSelectedListener listener) {
        this.languages = languages;
        this.selectedCode = selectedCode;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ViewholderLanguageBinding binding = ViewholderLanguageBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Language lang = languages.get(position);
        boolean isSelected = lang.getCode().equals(selectedCode);

        holder.binding.tvFlag.setText(lang.getFlagEmoji());
        holder.binding.tvLanguageName.setText(lang.getName());
        holder.binding.tvNativeName.setText(lang.getNativeName());
        holder.binding.ivCheck.setVisibility(isSelected ? View.VISIBLE : View.GONE);
        holder.binding.languageRow.setBackgroundResource(
                isSelected ? R.drawable.bg_language_item_selected : R.drawable.bg_language_item_unselected);

        holder.binding.languageRow.setOnClickListener(v -> {
            // Notify only the previously-selected and newly-selected rows — no full rebuild
            int prevPos = indexOfCode(selectedCode);
            selectedCode = lang.getCode();
            if (prevPos >= 0) notifyItemChanged(prevPos);
            notifyItemChanged(position);
            if (listener != null) listener.onLanguageSelected(lang);
        });
    }

    @Override
    public int getItemCount() { return languages.size(); }

    private int indexOfCode(String code) {
        if (code == null) return -1;
        for (int i = 0; i < languages.size(); i++) {
            if (code.equals(languages.get(i).getCode())) return i;
        }
        return -1;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ViewholderLanguageBinding binding;

        ViewHolder(ViewholderLanguageBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
