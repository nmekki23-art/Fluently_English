package com.miashs.fluentlyenglish;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

public final class AppLanguage {

    private static final String PREFERENCES = "app_language";
    private static final String KEY_LANGUAGE = "language_tag";
    public static final String ENGLISH = "en";
    public static final String ARABIC = "ar";

    private AppLanguage() {
    }

    public static String getSavedLanguage(Context context) {
        return preferences(context).getString(KEY_LANGUAGE, ENGLISH);
    }

    public static void setLanguage(Context context, String languageTag) {
        if (!ENGLISH.equals(languageTag) && !ARABIC.equals(languageTag)) {
            throw new IllegalArgumentException("Only English and Arabic are supported.");
        }
        preferences(context).edit().putString(KEY_LANGUAGE, languageTag).apply();
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag));
    }

    public static void applySavedLanguage(Context context) {
        String languageTag = getSavedLanguage(context);
        String currentTag = AppCompatDelegate.getApplicationLocales().toLanguageTags();
        if (!languageTag.equals(currentTag)) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag));
        }
    }

    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext().getSharedPreferences(
                PREFERENCES, Context.MODE_PRIVATE);
    }
}
