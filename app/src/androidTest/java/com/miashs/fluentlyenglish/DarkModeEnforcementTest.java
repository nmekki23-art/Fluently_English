package com.miashs.fluentlyenglish;

import android.content.res.Configuration;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;

@RunWith(AndroidJUnit4.class)
public class DarkModeEnforcementTest {

    @Test
    public void applicationUsesDarkModeAcrossActivityLaunches() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES,
                AppCompatDelegate.getDefaultNightMode());
        assertActivityUsesDarkMode();
        assertActivityUsesDarkMode();
    }

    private static void assertActivityUsesDarkMode() {
        try (ActivityScenario<LoginActivity> scenario =
                     ActivityScenario.launch(LoginActivity.class)) {
            scenario.onActivity(activity -> {
                assertEquals(Configuration.UI_MODE_NIGHT_YES,
                        activity.getResources().getConfiguration().uiMode
                                & Configuration.UI_MODE_NIGHT_MASK);
                assertEquals(0xff111827, activity.getColor(R.color.dashboard_surface));
                assertEquals(0xfff8fafc, activity.getColor(R.color.auth_text));
            });
        }
    }
}
