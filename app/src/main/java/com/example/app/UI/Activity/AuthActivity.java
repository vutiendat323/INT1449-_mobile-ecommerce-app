package com.example.app.UI.Activity;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.app.Data.Remote.Api.APIClient;
import com.example.app.R;
import com.example.app.Util.LocaleHelper;
import com.example.app.Util.TokenManager;


public class AuthActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        APIClient.init(this);
        String savedToken = TokenManager.getToken(this);
        if (savedToken != null && !savedToken.isEmpty()) {
            APIClient.setToken(savedToken);
            Intent intent = new Intent(this, ShopActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            return;
        }

        setContentView(R.layout.activity_main);
    }
}
