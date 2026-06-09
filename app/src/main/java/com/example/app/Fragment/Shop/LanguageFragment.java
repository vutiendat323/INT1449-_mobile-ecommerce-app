package com.example.app.Fragment.Shop;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.app.Adapter.LanguageAdapter;
import com.example.app.Domain.Model.Language;
import com.example.app.UI.Activity.ShopActivity;
import com.example.app.Util.LocaleHelper;
import com.example.app.databinding.FragmentLanguageBinding;

import java.util.Arrays;
import java.util.List;

public class LanguageFragment extends Fragment {

    private FragmentLanguageBinding binding;
    private LanguageAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentLanguageBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        String savedCode = LocaleHelper.getSavedLanguage(requireContext());

        List<Language> languages = Arrays.asList(
                new Language(LocaleHelper.LANG_EN, "English", "English", "🇬🇧"),
                new Language(LocaleHelper.LANG_VI, "Vietnamese", "Tiếng Việt", "🇻🇳")
        );

        adapter = new LanguageAdapter(languages, savedCode, language -> {
            if (!language.getCode().equals(LocaleHelper.getSavedLanguage(requireContext()))) {
                LocaleHelper.saveLanguage(requireContext(), language.getCode());
                // Use a clean Intent restart instead of recreate() to avoid ANR
                // caused by rebuilding ViewPager2 with 5 nested NavHostFragments
                if (getView() != null) {
                    getView().post(() -> {
                        Intent intent = new Intent(requireActivity(), ShopActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
                        requireActivity().startActivity(intent);
                    });
                }
            }
        });

        binding.rvLanguages.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvLanguages.setAdapter(adapter);

        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
