package com.miashs.fluentlyenglish;

import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.espresso.Espresso;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.miashs.fluentlyenglish.auth.SessionManager;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

@RunWith(AndroidJUnit4.class)
public class AuthScreensTest {

    @Before
    public void clearExistingSession() {
        new SessionManager(InstrumentationRegistry.getInstrumentation().getTargetContext())
                .clearSession();
    }

    @Test
    public void loginScreenInflates() {
        try (ActivityScenario<LoginActivity> ignored =
                     ActivityScenario.launch(LoginActivity.class)) {
            Espresso.onView(withId(R.id.emailInput)).check(matches(isDisplayed()));
            Espresso.onView(withId(R.id.passwordInput)).check(matches(isDisplayed()));
            Espresso.onView(withId(R.id.loginButton)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void registrationScreenInflates() {
        try (ActivityScenario<RegisterActivity> ignored =
                     ActivityScenario.launch(RegisterActivity.class)) {
            Espresso.onView(withId(R.id.nameInput)).check(matches(isDisplayed()));
            Espresso.onView(withId(R.id.ageInput)).check(matches(isDisplayed()));
            Espresso.onView(withId(R.id.emailInput)).check(matches(isDisplayed()));
            Espresso.onView(withId(R.id.passwordInput)).check(matches(isDisplayed()));
            Espresso.onView(withId(R.id.confirmPasswordInput)).check(matches(isDisplayed()));
            Espresso.onView(withId(R.id.levelInput)).check(matches(isDisplayed()));
            Espresso.onView(withId(R.id.registerButton)).check(matches(isDisplayed()));
        }
    }
}
