package com.miashs.fluentlyenglish;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

public class FluentlyEnglishApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        enforceDarkMode();
    }

    static void enforceDarkMode() {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
    }
}
