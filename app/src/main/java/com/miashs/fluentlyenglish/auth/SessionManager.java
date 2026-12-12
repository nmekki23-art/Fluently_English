package com.miashs.fluentlyenglish.auth;

import android.content.Context;
import android.content.SharedPreferences;

public final class SessionManager {

    private static final String PREFERENCES_NAME = "fluently_session";
    private static final String KEY_LEARNER_ID = "learner_id";
    private static final int NO_SESSION = -1;

    private final SharedPreferences preferences;

    public SessionManager(Context context) {
        if (context == null) {
            throw new IllegalArgumentException("Context must not be null.");
        }
        preferences = context.getApplicationContext().getSharedPreferences(
                PREFERENCES_NAME,
                Context.MODE_PRIVATE
        );
    }

    public void saveSession(int learnerId) {
        if (learnerId <= 0) {
            throw new IllegalArgumentException("A valid learner ID is required.");
        }
        preferences.edit().putInt(KEY_LEARNER_ID, learnerId).apply();
    }

    public int getCurrentLearnerId() {
        int learnerId = preferences.getInt(KEY_LEARNER_ID, NO_SESSION);
        return learnerId > 0 ? learnerId : NO_SESSION;
    }

    public int requireCurrentLearnerId() {
        int learnerId = getCurrentLearnerId();
        if (learnerId == NO_SESSION) {
            throw new IllegalStateException("No learner is currently signed in.");
        }
        return learnerId;
    }

    public boolean isLoggedIn() {
        return getCurrentLearnerId() != NO_SESSION;
    }

    public void clearSession() {
        preferences.edit().remove(KEY_LEARNER_ID).apply();
    }
}
