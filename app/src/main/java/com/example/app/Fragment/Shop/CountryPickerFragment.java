package com.example.app.Fragment.Shop;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.app.Adapter.CountryAdapter;
import com.example.app.databinding.FragmentCountryPickerBinding;

import java.util.Arrays;
import java.util.List;

public class CountryPickerFragment extends Fragment {

    public static final String RESULT_KEY = "country_picker_result";
    public static final String SELECTED_COUNTRY_KEY = "selected_country";
    public static final String ARG_CURRENT_COUNTRY = "current_country";

    private FragmentCountryPickerBinding binding;
    private CountryAdapter adapter;
    private String currentSelected = "";

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentCountryPickerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            currentSelected = getArguments().getString(ARG_CURRENT_COUNTRY, "");
        }

        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack());

        renderSelectedPill();

        List<String> countries = buildCountryList();
        adapter = new CountryAdapter(countries, currentSelected);
        adapter.setListener(name -> {
            Bundle result = new Bundle();
            result.putString(SELECTED_COUNTRY_KEY, name);
            getParentFragmentManager().setFragmentResult(RESULT_KEY, result);
            NavHostFragment.findNavController(CountryPickerFragment.this).popBackStack();
        });

        binding.rvCountries.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvCountries.setAdapter(adapter);
    }

    private void renderSelectedPill() {
        if (currentSelected == null || currentSelected.isEmpty()) {
            binding.pillSelected.setVisibility(View.GONE);
        } else {
            binding.pillSelected.setVisibility(View.VISIBLE);
            binding.tvSelectedCountry.setText(currentSelected);
        }
    }

    private List<String> buildCountryList() {
        return Arrays.asList(
            "An Giang", "Bà Rịa - Vũng Tàu", "Bắc Giang", "Bắc Kạn", "Bạc Liêu",
            "Bắc Ninh", "Bến Tre", "Bình Định", "Bình Dương", "Bình Phước",
            "Bình Thuận", "Cà Mau", "Cần Thơ", "Cao Bằng", "Đà Nẵng",
            "Đắk Lắk", "Đắk Nông", "Điện Biên", "Đồng Nai", "Đồng Tháp",
            "Gia Lai", "Hà Giang", "Hà Nam", "Hà Nội", "Hà Tĩnh",
            "Hải Dương", "Hải Phòng", "Hậu Giang", "Hòa Bình", "Hưng Yên",
            "Khánh Hòa", "Kiên Giang", "Kon Tum", "Lai Châu", "Lâm Đồng",
            "Lạng Sơn", "Lào Cai", "Long An", "Nam Định", "Nghệ An",
            "Ninh Bình", "Ninh Thuận", "Phú Thọ", "Phú Yên", "Quảng Bình",
            "Quảng Nam", "Quảng Ngãi", "Quảng Ninh", "Quảng Trị", "Sóc Trăng",
            "Sơn La", "Tây Ninh", "Thái Bình", "Thái Nguyên", "Thanh Hóa",
            "Thừa Thiên Huế", "Tiền Giang", "TP. Hồ Chí Minh", "Trà Vinh",
            "Tuyên Quang", "Vĩnh Long", "Vĩnh Phúc", "Yên Bái"
        );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
