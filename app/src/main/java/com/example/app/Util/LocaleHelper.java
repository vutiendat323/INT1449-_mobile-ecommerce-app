package com.example.app.Util;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import java.util.Locale;

public class LocaleHelper {

    public static final String PREFS_NAME = "app_prefs";
    public static final String KEY_LANGUAGE = "selected_language";
    public static final String LANG_EN = "en";
    public static final String LANG_VI = "vi";

    public static Context wrap(Context context) {
        String langCode = getSavedLanguage(context);
        return applyLocale(context, langCode);
    }

    public static String getSavedLanguage(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_LANGUAGE, LANG_EN);
    }

    public static void saveLanguage(Context context, String langCode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LANGUAGE, langCode)
                .apply();
    }

    private static Context applyLocale(Context context, String langCode) {
        Locale locale = new Locale(langCode);
        Locale.setDefault(locale);
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(locale);
        return context.createConfigurationContext(config);
    }
}
