package com.miashs.fluentlyenglish;

import android.content.Context;
import android.view.View;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.Espresso;
import androidx.test.espresso.action.ViewActions;
import androidx.test.espresso.assertion.ViewAssertions;
import androidx.test.espresso.matcher.ViewMatchers;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;

@RunWith(AndroidJUnit4.class)
public class LocalizationTest {

    @Test
    public void languageSelectionPersistsAndAppliesRightToLeftLayout() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        AppLanguage.setLanguage(context, AppLanguage.ENGLISH);
        try {
            try (ActivityScenario<SettingsActivity> scenario =
                         ActivityScenario.launch(SettingsActivity.class)) {
                Espresso.onView(ViewMatchers.withId(R.id.languageSelector))
                        .perform(ViewActions.click());
                Espresso.onView(ViewMatchers.withText(R.string.language_arabic))
                        .perform(ViewActions.click());
                waitForArabicSettings(scenario);
            }

            assertEquals(AppLanguage.ARABIC, AppLanguage.getSavedLanguage(context));
            try (ActivityScenario<SettingsActivity> restarted =
                         ActivityScenario.launch(SettingsActivity.class)) {
                waitForArabicSettings(restarted);
                restarted.onActivity(activity -> {
                    assertEquals("الإعدادات", activity.getString(R.string.settings_title));
                    assertEquals(View.LAYOUT_DIRECTION_RTL,
                            activity.findViewById(R.id.settingsRoot).getLayoutDirection());
                    View placement = activity.getLayoutInflater()
                            .inflate(R.layout.activity_placement_intro, null);
                    assertEquals(View.LAYOUT_DIRECTION_RTL, placement.getLayoutDirection());
                    assertEquals("اكتشف نقطة البداية المناسبة لك",
                            activity.getString(R.string.placement_intro_title));
                });
            }
        } finally {
            AppLanguage.setLanguage(context, AppLanguage.ENGLISH);
        }
    }

    private static void waitForArabicSettings(ActivityScenario<SettingsActivity> scenario)
            throws InterruptedException {
        for (int attempt = 0; attempt < 50; attempt++) {
            boolean[] arabic = {false};
            scenario.onActivity(activity -> arabic[0] = AppLanguage.ARABIC.equals(
                    AppLanguage.getSavedLanguage(activity))
                    && "الإعدادات".equals(activity.getString(R.string.settings_title)));
            if (arabic[0]) {
                Espresso.onView(ViewMatchers.withText(R.string.settings_title))
                        .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));
                return;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Arabic resources were not applied.");
    }

}
