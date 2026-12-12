package com.miashs.fluentlyenglish;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.miashs.fluentlyenglish.auth.SessionManager;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;
import com.miashs.fluentlyenglish.data.entity.Favorite;
import com.miashs.fluentlyenglish.data.entity.Learner;
import com.miashs.fluentlyenglish.data.entity.LessonProgress;
import com.miashs.fluentlyenglish.data.entity.Vocabulary;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final String STATE_SELECTED_TAB = "selected_tab";

    private SessionManager sessionManager;
    private BottomNavigationView bottomNavigation;
    private ViewGroup contentContainer;
    private View settingsButton;
    private int selectedTab = R.id.nav_home;
    private String learnerName = "";
    private boolean learnerReady;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        sessionManager = new SessionManager(this);
        bottomNavigation = findViewById(R.id.bottomNavigation);
        contentContainer = findViewById(R.id.contentContainer);
        settingsButton = findViewById(R.id.settingsButton);

        if (savedInstanceState != null) {
            selectedTab = savedInstanceState.getInt(STATE_SELECTED_TAB, R.id.nav_home);
        }
        bottomNavigation.setOnItemSelectedListener(item -> {
            selectedTab = item.getItemId();
            if (learnerReady) {
                showSelectedPage();
            }
            return true;
        });
        settingsButton.setOnClickListener(view ->
                startActivity(new Intent(this, SettingsActivity.class)));
        bottomNavigation.setSelectedItemId(selectedTab);

        int learnerId = sessionManager.getCurrentLearnerId();
        if (learnerId <= 0) {
            openLogin();
            return;
        }

        bottomNavigation.setEnabled(false);
        settingsButton.setEnabled(false);
        DatabaseExecutor.get().execute(() -> {
            try {
                Learner learner = AppDatabase.getDatabase(getApplicationContext())
                        .learnerDao()
                        .getById(learnerId);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (sessionManager.getCurrentLearnerId() != learnerId || learner == null) {
                        sessionManager.clearSession();
                        openLogin();
                        return;
                    }
                    learnerName = learner.getName() == null ? "" : learner.getName().trim();
                    learnerReady = true;
                    bottomNavigation.setEnabled(true);
                    settingsButton.setEnabled(true);
                    showSelectedPage();
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not restore the signed-in learner.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        sessionManager.clearSession();
                        openLogin();
                    }
                });
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt(STATE_SELECTED_TAB, selectedTab);
        super.onSaveInstanceState(outState);
    }

    private void showSelectedPage() {
        int layoutId;
        if (selectedTab == R.id.nav_lessons) {
            layoutId = R.layout.page_lessons;
        } else if (selectedTab == R.id.nav_progress) {
            layoutId = R.layout.page_progress;
        } else if (selectedTab == R.id.nav_favorites) {
            layoutId = R.layout.page_favorites;
        } else if (selectedTab == R.id.nav_profile) {
            layoutId = R.layout.page_profile;
        } else {
            layoutId = R.layout.page_home;
        }

        View page = LayoutInflater.from(this).inflate(layoutId, contentContainer, false);
        contentContainer.removeAllViews();
        contentContainer.addView(page);

        if (selectedTab == R.id.nav_home) {
            TextView greeting = page.findViewById(R.id.homeGreeting);
            if (greeting != null && !learnerName.isEmpty()) {
                greeting.setText(getString(R.string.home_greeting_named, firstName(learnerName)));
            }
            View continueButton = page.findViewById(R.id.continueLearningButton);
            if (continueButton != null) {
                continueButton.setOnClickListener(view ->
                        bottomNavigation.setSelectedItemId(R.id.nav_lessons));
            }
        } else if (selectedTab == R.id.nav_profile) {
            loadProfile(page);
        } else if (selectedTab == R.id.nav_progress) {
            loadProgress(page);
        } else if (selectedTab == R.id.nav_favorites) {
            loadFavorites(page);
        } else if (selectedTab == R.id.nav_lessons) {
            View startButton = page.findViewById(R.id.startLessonButton);
            if (startButton != null) {
                startButton.setOnClickListener(view ->
                        android.widget.Toast.makeText(this, R.string.lessons_coming_soon,
                                android.widget.Toast.LENGTH_SHORT).show());
            }
        }
    }

    private void loadProgress(View page) {
        TextView completedCount = page.findViewById(R.id.progressCompletedCount);
        TextView startedCount = page.findViewById(R.id.progressStartedCount);
        TextView emptyNote = page.findViewById(R.id.progressEmptyNote);
        TextView error = page.findViewById(R.id.progressError);
        int learnerId = sessionManager.getCurrentLearnerId();

        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                List<LessonProgress> progress =
                        database.lessonProgressDao().getByLearner(learnerId);
                int completed = database.lessonProgressDao().countCompletedByLearner(learnerId);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || page.getParent() == null) {
                        return;
                    }
                    completedCount.setText(String.valueOf(completed));
                    startedCount.setText(String.valueOf(Math.max(0, progress.size() - completed)));
                    emptyNote.setVisibility(progress.isEmpty() ? View.VISIBLE : View.GONE);
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not load learning progress.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed() && page.getParent() != null) {
                        emptyNote.setVisibility(View.GONE);
                        error.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    private void loadFavorites(View page) {
        View emptyState = page.findViewById(R.id.favoritesEmptyState);
        android.widget.LinearLayout favoritesList = page.findViewById(R.id.favoritesList);
        TextView error = page.findViewById(R.id.favoritesError);
        int learnerId = sessionManager.getCurrentLearnerId();

        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                List<Favorite> savedFavorites =
                        database.favoriteDao().getByLearner(learnerId);
                List<Vocabulary> vocabulary = new ArrayList<>();
                for (Favorite favorite : savedFavorites) {
                    Vocabulary word = database.vocabularyDao()
                            .getById(favorite.getVocabularyId());
                    if (word != null) {
                        vocabulary.add(word);
                    }
                }
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || page.getParent() == null) {
                        return;
                    }
                    favoritesList.removeAllViews();
                    for (Vocabulary word : vocabulary) {
                        View item = LayoutInflater.from(this)
                                .inflate(R.layout.item_favorite, favoritesList, false);
                        TextView wordText = item.findViewById(R.id.favoriteWord);
                        TextView translationText = item.findViewById(R.id.favoriteTranslation);
                        wordText.setText(word.getWord());
                        translationText.setText(word.getTranslation());
                        favoritesList.addView(item);
                    }
                    emptyState.setVisibility(vocabulary.isEmpty() ? View.VISIBLE : View.GONE);
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not load favorite vocabulary.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed() && page.getParent() != null) {
                        emptyState.setVisibility(View.GONE);
                        error.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    private void loadProfile(View page) {
        TextView name = page.findViewById(R.id.profileName);
        TextView email = page.findViewById(R.id.profileEmail);
        TextView age = page.findViewById(R.id.profileAge);
        TextView level = page.findViewById(R.id.profileLevel);
        TextView language = page.findViewById(R.id.profileLanguage);
        TextView error = page.findViewById(R.id.profileError);
        int learnerId = sessionManager.getCurrentLearnerId();

        DatabaseExecutor.get().execute(() -> {
            try {
                Learner learner = AppDatabase.getDatabase(getApplicationContext())
                        .learnerDao()
                        .getById(learnerId);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || page.getParent() == null) {
                        return;
                    }
                    if (learner == null) {
                        error.setText(R.string.profile_load_error);
                        error.setVisibility(View.VISIBLE);
                        return;
                    }
                    name.setText(learner.getName());
                    email.setText(learner.getEmail());
                    age.setText(getString(R.string.profile_age_value, learner.getAge()));
                    level.setText(learner.getLevel());
                    String preferredLanguage = learner.getPreferredLanguage();
                    language.setText(preferredLanguage == null || preferredLanguage.trim().isEmpty()
                            ? getString(R.string.profile_language_not_set)
                            : preferredLanguage);
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not load the learner profile.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed() && page.getParent() != null) {
                        error.setText(R.string.profile_load_error);
                        error.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    private static String firstName(String name) {
        int separator = name.indexOf(' ');
        return separator > 0 ? name.substring(0, separator) : name;
    }

    private void openLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
