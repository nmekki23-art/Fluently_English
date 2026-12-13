package com.miashs.fluentlyenglish;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public final class AppTheme {

    public static final String SYSTEM = "system";
    public static final String LIGHT = "light";
    public static final String DARK = "dark";
    private static final String PREFERENCES = "app_theme";
    private static final String KEY_THEME = "theme_mode";

    private AppTheme() {
    }

    public static String getSavedTheme(Context context) {
        return preferences(context).getString(KEY_THEME, SYSTEM);
    }

    public static void setTheme(Context context, String theme) {
        if (!SYSTEM.equals(theme) && !LIGHT.equals(theme) && !DARK.equals(theme)) {
            throw new IllegalArgumentException("Unsupported theme mode.");
        }
        preferences(context).edit().putString(KEY_THEME, theme).apply();
        apply(theme);
    }

    public static void applySavedTheme(Context context) {
        apply(getSavedTheme(context));
    }

    public static String nextTheme(Context context) {
        String current = getSavedTheme(context);
        String next = LIGHT.equals(current) ? DARK : LIGHT;
        setTheme(context, next);
        return next;
    }

    private static void apply(String theme) {
        int mode = DARK.equals(theme) ? AppCompatDelegate.MODE_NIGHT_YES
                : LIGHT.equals(theme) ? AppCompatDelegate.MODE_NIGHT_NO
                : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
    }
}
