package com.miashs.fluentlyenglish;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.miashs.fluentlyenglish.auth.SessionManager;

public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DURATION_MS = 450L;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable openNextScreen = () -> {
        Intent intent = new Intent(this, new SessionManager(this).isLoggedIn()
                ? MainActivity.class : LoginActivity.class);
        startActivity(intent);
        finish();
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AppTheme.applySavedTheme(this);
        AppLanguage.applySavedLanguage(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        handler.postDelayed(openNextScreen, SPLASH_DURATION_MS);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(openNextScreen);
        super.onDestroy();
    }
}
