package com.example.app.ViewModel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.app.Data.Remote.Model.ProductReviewsPageResponse;
import com.example.app.Data.Remote.Model.ReviewResponse;
import com.example.app.Data.Repository.ReviewRepository;
import com.example.app.Util.NetworkResult;

public class ReviewViewModel extends ViewModel {
    private final ReviewRepository repository = new ReviewRepository();

    public void submitReview(long orderId, long productId, int rating, String comment) {
        repository.submitReview(orderId, productId, rating, comment);
    }

    public LiveData<NetworkResult<ReviewResponse>> getSubmitStatus() {
        return repository.getSubmitStatus();
    }

    public void resetSubmitStatus() {
        repository.resetSubmitStatus();
    }

    public void loadProductReviews(long productId, String sort) {
        repository.loadProductReviews(productId, sort);
    }

    public LiveData<NetworkResult<ProductReviewsPageResponse>> getProductReviews() {
        return repository.getProductReviews();
    }
}
