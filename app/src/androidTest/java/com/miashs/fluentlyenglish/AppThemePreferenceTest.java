package com.miashs.fluentlyenglish;

import android.content.Context;
import android.content.res.Configuration;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.appcompat.app.AppCompatDelegate;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;

@RunWith(AndroidJUnit4.class)
public class AppThemePreferenceTest {

    @Test
    public void savesThemePreferenceAcrossReads() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        AppTheme.setTheme(context, AppTheme.DARK);
        assertEquals(AppTheme.DARK, AppTheme.getSavedTheme(context));
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES,
                AppCompatDelegate.getDefaultNightMode());
        AppTheme.setTheme(context, AppTheme.SYSTEM);
        assertEquals(AppTheme.SYSTEM, AppTheme.getSavedTheme(context));
    }

    @Test
    public void lightAndDarkResourcePalettesRenderDifferentSurfaces() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Configuration configuration = new Configuration(context.getResources().getConfiguration());
        configuration.uiMode = (configuration.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                | Configuration.UI_MODE_NIGHT_YES;
        Context darkContext = context.createConfigurationContext(configuration);
        assertEquals(0xff111827, darkContext.getColor(R.color.dashboard_surface));

        configuration.uiMode = (configuration.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                | Configuration.UI_MODE_NIGHT_NO;
        Context lightContext = context.createConfigurationContext(configuration);
        assertEquals(0xffffffff, lightContext.getColor(R.color.dashboard_surface));
    }
}
