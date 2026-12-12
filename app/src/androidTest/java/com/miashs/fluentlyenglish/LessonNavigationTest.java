package com.miashs.fluentlyenglish;

import android.content.Context;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.Espresso;
import androidx.test.espresso.action.ViewActions;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.miashs.fluentlyenglish.auth.SessionManager;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;
import com.miashs.fluentlyenglish.data.entity.Learner;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

@RunWith(AndroidJUnit4.class)
public class LessonNavigationTest {

    @Test
    public void navigatesFromLevelToLessonContentAndBack() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        AppDatabase database = AppDatabase.getDatabase(context);
        SessionManager sessionManager = new SessionManager(context);
        String email = "phase4-" + System.currentTimeMillis() + "@example.test";
        long learnerId = DatabaseExecutor.get().submit(() -> database.learnerDao().insert(
                new Learner(0, "Lesson Test", 25, "A1", email, "hash", "salt",
                        Learner.ROLE_LEARNER, "ar", System.currentTimeMillis())))
                .get(30, TimeUnit.SECONDS);
        sessionManager.saveSession((int) learnerId);

        try (ActivityScenario<MainActivity> scenario =
                     ActivityScenario.launch(MainActivity.class)) {
            waitForDashboard(scenario);
            Espresso.onView(withId(R.id.nav_lessons)).perform(click());
            waitForView(R.id.levelA1);

            Espresso.onView(withId(R.id.levelA1)).perform(click());
            waitForText("Greetings and introductions");
            Espresso.onView(withText("Greetings and introductions")).perform(click());
            waitForText("مرحبا");

            Espresso.onView(withId(R.id.completeLessonButton))
                    .perform(ViewActions.scrollTo(), click());
            waitForViewText(R.id.detailCompletionLabel, R.string.lesson_status_completed);
            Espresso.onView(withId(R.id.detailBackButton)).perform(click());
            waitForText("Greetings and introductions");
            Espresso.pressBack();
            waitForView(R.id.levelA1);
        } finally {
            sessionManager.clearSession();
            DatabaseExecutor.get().submit(() -> {
                Learner learner = database.learnerDao().getById((int) learnerId);
                if (learner != null) {
                    database.learnerDao().delete(learner);
                }
            }).get(30, TimeUnit.SECONDS);
        }
    }

    private static void waitForDashboard(ActivityScenario<MainActivity> scenario)
            throws InterruptedException {
        for (int attempt = 0; attempt < 50; attempt++) {
            boolean[] ready = {false};
            scenario.onActivity(activity -> {
                BottomNavigationView navigation =
                        activity.findViewById(R.id.bottomNavigation);
                ready[0] = navigation != null && navigation.isEnabled();
            });
            if (ready[0]) {
                return;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Dashboard session did not finish loading.");
    }

    private static void waitForView(int viewId) throws InterruptedException {
        for (int attempt = 0; attempt < 50; attempt++) {
            try {
                Espresso.onView(withId(viewId)).check(matches(isDisplayed()));
                return;
            } catch (AssertionError | RuntimeException ignored) {
                Thread.sleep(100);
            }
        }
        Espresso.onView(withId(viewId)).check(matches(isDisplayed()));
    }

    private static void waitForText(String text) throws InterruptedException {
        for (int attempt = 0; attempt < 50; attempt++) {
            try {
                Espresso.onView(withText(text)).check(matches(isDisplayed()));
                return;
            } catch (AssertionError | RuntimeException ignored) {
                Thread.sleep(100);
            }
        }
        Espresso.onView(withText(text)).check(matches(isDisplayed()));
    }

    private static void waitForViewText(int viewId, int stringId) throws InterruptedException {
        for (int attempt = 0; attempt < 50; attempt++) {
            try {
                Espresso.onView(withId(viewId))
                        .check(matches(withText(stringId)));
                return;
            } catch (AssertionError | RuntimeException ignored) {
                Thread.sleep(100);
            }
        }
        Espresso.onView(withId(viewId)).check(matches(withText(stringId)));
    }
}
