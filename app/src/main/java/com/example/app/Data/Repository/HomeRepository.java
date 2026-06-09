package com.example.app.Data.Repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.app.Domain.Model.Banner;

import java.util.ArrayList;

public class HomeRepository {

    private static final String[] BANNER_URLS = {
            "https://res.cloudinary.com/dkikc5ywq/image/upload/v1741202773/banner_1_vqsiey.png",
            "https://res.cloudinary.com/dkikc5ywq/image/upload/v1741337427/banner_2_ikyyvu.png",
    };

    public LiveData<ArrayList<Banner>> loadBanner() {
        MutableLiveData<ArrayList<Banner>> listData = new MutableLiveData<>();
        ArrayList<Banner> list = new ArrayList<>();
        for (String url : BANNER_URLS) {
            list.add(new Banner(url));
        }
        listData.setValue(list);
        return listData;
    }
}
