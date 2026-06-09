package com.example.app.Fragment.Shop;

import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.app.Adapter.ReviewsAdapter;
import com.example.app.Data.Remote.Model.ProductReviewsPageResponse;
import com.example.app.Data.Remote.Model.ReviewResponse;
import com.example.app.Util.NetworkResult;
import com.example.app.ViewModel.ReviewViewModel;
import com.example.app.databinding.FragmentReviewsBinding;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

public class ReviewsFragment extends Fragment {

    private FragmentReviewsBinding binding;
    private ReviewsAdapter adapter;
    private ReviewViewModel viewModel;
    private long currentProductId = -1;
    private String currentSort = "relevant";

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentReviewsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());

        adapter = new ReviewsAdapter();
        binding.rvReviews.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvReviews.setAdapter(adapter);
        binding.rvReviews.setOverScrollMode(View.OVER_SCROLL_NEVER);

        viewModel = new ViewModelProvider(this).get(ReviewViewModel.class);

        currentProductId = getArguments() != null ? getArguments().getLong("productId", -1) : -1;

        setupSortMenu();

        viewModel.getProductReviews().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Success) {
                ProductReviewsPageResponse data = ((NetworkResult.Success<ProductReviewsPageResponse>) result).getData();
                bindData(data);
            } else if (result instanceof NetworkResult.Error) {
                binding.tvReviewCount.setText("0 Reviews");
                binding.tvOverallScore.setText("0.0");
                binding.tvRatingCount.setText("0 Ratings");
                adapter.setItems(new ArrayList<>());
            }
        });

        if (currentProductId != -1) {
            viewModel.loadProductReviews(currentProductId, currentSort);
        }
    }

    private void setupSortMenu() {
        binding.btnSortFilter.setOnClickListener(anchor -> {
            PopupMenu popup = new PopupMenu(requireContext(), anchor);
            popup.getMenu().add(0, 0, 0, getString(com.example.app.R.string.reviews_most_relevant));
            popup.getMenu().add(0, 1, 1, getString(com.example.app.R.string.reviews_sort_newest));
            popup.getMenu().add(0, 2, 2, getString(com.example.app.R.string.reviews_sort_highest));
            popup.getMenu().add(0, 3, 3, getString(com.example.app.R.string.reviews_sort_lowest));
            popup.setOnMenuItemClickListener(item -> {
                String sort;
                int labelRes;
                switch (item.getItemId()) {
                    case 1: sort = "newest";   labelRes = com.example.app.R.string.reviews_sort_newest;  break;
                    case 2: sort = "highest";  labelRes = com.example.app.R.string.reviews_sort_highest; break;
                    case 3: sort = "lowest";   labelRes = com.example.app.R.string.reviews_sort_lowest;  break;
                    default: sort = "relevant"; labelRes = com.example.app.R.string.reviews_most_relevant;
                }
                if (!sort.equals(currentSort)) {
                    currentSort = sort;
                    binding.tvSortLabel.setText(labelRes);
                    if (currentProductId != -1) {
                        viewModel.loadProductReviews(currentProductId, currentSort);
                    }
                }
                return true;
            });
            popup.show();
        });
    }

    private void bindData(ProductReviewsPageResponse data) {
        ProductReviewsPageResponse.Stats stats = data.getStats();
        int total = stats.getTotal();
        double avg = stats.getAvgRating();

        String score = avg == Math.floor(avg) ? String.valueOf((int) avg) : String.format(Locale.US, "%.1f", avg);
        binding.tvOverallScore.setText(score);
        binding.tvRatingCount.setText(total + " Ratings");
        binding.tvReviewCount.setText(total + " Reviews");

        // 5th star alpha reflects the fractional part of avg_rating
        float star5Alpha = (float) (avg - Math.floor(avg));
        if (avg >= 5.0) star5Alpha = 1.0f;
        else if (star5Alpha < 0.25f) star5Alpha = 0.25f;
        binding.ivOverallStar5.setAlpha(star5Alpha);

        // Distribution bars — scale relative to the highest bar
        int c5 = stats.getCount(5);
        int c4 = stats.getCount(4);
        int c3 = stats.getCount(3);
        int c2 = stats.getCount(2);
        int c1 = stats.getCount(1);
        int max = Math.max(1, Math.max(c5, Math.max(c4, Math.max(c3, Math.max(c2, c1)))));

        setBarFraction(binding.bar5, (float) c5 / max);
        setBarFraction(binding.bar4, (float) c4 / max);
        setBarFraction(binding.bar3, (float) c3 / max);
        setBarFraction(binding.bar2, (float) c2 / max);
        setBarFraction(binding.bar1, (float) c1 / max);

        // Review items
        List<ReviewsAdapter.ReviewItem> items = new ArrayList<>();
        if (data.getItems() != null) {
            for (ReviewResponse r : data.getItems()) {
                String name = r.getUserName() != null ? r.getUserName() : "User";
                String comment = r.getComment() != null && !r.getComment().isEmpty()
                        ? r.getComment() : "";
                String time = formatRelativeTime(r.getCreatedAt());
                items.add(new ReviewsAdapter.ReviewItem(r.getRating(), comment, name, time));
            }
        }
        adapter.setItems(items);
    }

    private void setBarFraction(View bar, float fraction) {
        bar.post(() -> {
            if (binding == null) return;
            View parent = (View) bar.getParent();
            if (parent == null) return;
            ViewGroup.LayoutParams lp = bar.getLayoutParams();
            if (lp == null) return;
            lp.width = Math.max((int) (parent.getWidth() * fraction), 0);
            bar.setLayoutParams(lp);
        });
    }

    private String formatRelativeTime(String isoDateTime) {
        if (isoDateTime == null) return "";
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date date = sdf.parse(isoDateTime);
            if (date == null) return isoDateTime;
            return DateUtils.getRelativeTimeSpanString(
                    date.getTime(),
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS
            ).toString();
        } catch (Exception e) {
            return isoDateTime;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
