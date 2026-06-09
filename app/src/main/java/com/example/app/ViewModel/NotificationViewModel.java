package com.example.app.ViewModel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.app.Data.Remote.Model.NotificationListResponse;
import com.example.app.Data.Remote.Model.NotificationPreferences;
import com.example.app.Data.Repository.NotificationRepository;
import com.example.app.Util.NetworkResult;

public class NotificationViewModel extends ViewModel {

    private final NotificationRepository repository = new NotificationRepository();

    public void load() {
        repository.loadNotifications(1, 50);
    }

    public void markRead(long id) {
        repository.markRead(id);
    }

    public void markAllRead() {
        repository.markAllRead();
    }

    public LiveData<NetworkResult<NotificationListResponse>> getListData() {
        return repository.getListData();
    }

    public void loadPreferences() {
        repository.loadPreferences();
    }

    public void savePreferences(NotificationPreferences prefs) {
        repository.savePreferences(prefs);
    }

    public LiveData<NetworkResult<NotificationPreferences>> getPreferencesData() {
        return repository.getPreferencesData();
    }
}
