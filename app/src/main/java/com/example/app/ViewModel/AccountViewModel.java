package com.example.app.ViewModel;

import android.content.Context;
import android.net.Uri;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.app.Data.Repository.AccountRepository;
import com.example.app.Data.Repository.CartRepository;
import com.example.app.Domain.Model.User;
import com.example.app.Util.NetworkResult;

public class AccountViewModel extends ViewModel {
    private final AccountRepository repository;
    private final LiveData<NetworkResult<User>> profileData;

    public AccountViewModel() {
        repository = new AccountRepository();
        this.profileData = repository.getProfileData();
        fetchUser();
    }

    public LiveData<NetworkResult<User>> getProfileData() {
        return profileData;
    }

    public void fetchUser() {
        repository.getUserProfile();
    }

    public void updateProfile(String fullName, String phone, String avatarUrl) {
        repository.updateProfile(fullName, phone, avatarUrl);
    }

    public LiveData<NetworkResult<User>> getUpdateProfileData() {
        return repository.getUpdateProfileData();
    }

    public void resetUpdateProfile() {
        repository.resetUpdateProfile();
    }

    public void uploadAvatarAndSave(Context context, Uri imageUri, String fullName, String phone) {
        repository.uploadAvatarThenSave(context, imageUri, fullName, phone);
    }
}
