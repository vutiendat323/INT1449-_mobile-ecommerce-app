package com.example.app.Data.Repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.app.Data.Remote.Api.APIClient;
import com.example.app.Data.Remote.Api.ReviewApi;
import com.example.app.Data.Remote.Model.ProductReviewsPageResponse;
import com.example.app.Data.Remote.Model.ReviewRequest;
import com.example.app.Data.Remote.Model.ReviewResponse;
import com.example.app.Util.ApiErrorParser;
import com.example.app.Util.NetworkResult;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ReviewRepository {
    private final ReviewApi reviewApi;
    private final MutableLiveData<NetworkResult<ReviewResponse>> submitStatus = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<ProductReviewsPageResponse>> reviewsData = new MutableLiveData<>();

    public ReviewRepository() {
        reviewApi = APIClient.getClient().create(ReviewApi.class);
    }

    public void submitReview(long orderId, long productId, int rating, String comment) {
        submitStatus.setValue(new NetworkResult.Loading<>());
        ReviewRequest req = new ReviewRequest(orderId, productId, rating, comment);
        reviewApi.submitReview(req).enqueue(new Callback<ReviewResponse>() {
            @Override
            public void onResponse(@NonNull Call<ReviewResponse> call,
                                   @NonNull Response<ReviewResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    submitStatus.postValue(new NetworkResult.Success<>(response.body()));
                } else {
                    submitStatus.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ReviewResponse> call, @NonNull Throwable t) {
                submitStatus.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public void loadProductReviews(long productId, String sort) {
        reviewsData.setValue(new NetworkResult.Loading<>());
        reviewApi.getProductReviews(productId, 1, 50, sort).enqueue(new Callback<ProductReviewsPageResponse>() {
            @Override
            public void onResponse(@NonNull Call<ProductReviewsPageResponse> call,
                                   @NonNull Response<ProductReviewsPageResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    reviewsData.postValue(new NetworkResult.Success<>(response.body()));
                } else {
                    reviewsData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromResponse(response), null));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ProductReviewsPageResponse> call, @NonNull Throwable t) {
                reviewsData.postValue(new NetworkResult.Error<>(ApiErrorParser.fromThrowable(t), null));
            }
        });
    }

    public LiveData<NetworkResult<ProductReviewsPageResponse>> getProductReviews() {
        return reviewsData;
    }

    public LiveData<NetworkResult<ReviewResponse>> getSubmitStatus() {
        return submitStatus;
    }

    public void resetSubmitStatus() {
        submitStatus.postValue(null);
    }

}
