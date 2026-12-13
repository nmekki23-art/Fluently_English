package com.miashs.fluentlyenglish;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.miashs.fluentlyenglish.auth.SessionManager;
import com.miashs.fluentlyenglish.auth.TeacherAuthorization;
import com.miashs.fluentlyenglish.data.database.AdvancementTestSeeder;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;
import com.miashs.fluentlyenglish.data.database.LessonContentSeeder;
import com.miashs.fluentlyenglish.data.entity.Exercise;
import com.miashs.fluentlyenglish.data.entity.ExerciseAttempt;
import com.miashs.fluentlyenglish.data.entity.Favorite;
import com.miashs.fluentlyenglish.data.entity.Learner;
import com.miashs.fluentlyenglish.data.entity.LearnerLevelHistory;
import com.miashs.fluentlyenglish.data.entity.LearnerLevelProgress;
import com.miashs.fluentlyenglish.data.entity.AdvancementTest;
import com.miashs.fluentlyenglish.data.entity.LearnerLevelProgress;
import com.miashs.fluentlyenglish.data.entity.Lesson;
import com.miashs.fluentlyenglish.data.entity.LessonProgress;
import com.miashs.fluentlyenglish.data.entity.PlacementTestResult;
import com.miashs.fluentlyenglish.data.entity.Quiz;
import com.miashs.fluentlyenglish.data.entity.QuizAttempt;
import com.miashs.fluentlyenglish.data.entity.StudyReminderPreference;
import com.miashs.fluentlyenglish.data.entity.Vocabulary;
import com.miashs.fluentlyenglish.learning.LearningProgressSummary;
import com.miashs.fluentlyenglish.learning.LearningProgressionService;
import com.miashs.fluentlyenglish.reminders.ReminderNotifications;
import com.miashs.fluentlyenglish.reminders.ReminderScheduler;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.text.DateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_PLACEMENT_LEVEL = "placement_level";
    private static final String TAG = "MainActivity";
    private static final String STATE_SELECTED_TAB = "selected_tab";
    private static final String STATE_SELECTED_LEVEL = "selected_level";
    private static final String STATE_ACTIVE_LESSON = "active_lesson";
    private static final String[] LEARNING_LEVELS = {"A1", "A2", "B1", "B2"};

    private SessionManager sessionManager;
    private BottomNavigationView bottomNavigation;
    private ViewGroup contentContainer;
    private View settingsButton;
    private int selectedTab = R.id.nav_home;
    private String learnerName = "";
    private String selectedLevel;
    private String assignedLevel;
    private int activeLessonId = -1;
    private boolean learnerReady;
    private boolean lessonSeedFailed;
    private androidx.activity.OnBackPressedCallback lessonBackCallback;
    private ActivityResultLauncher<String> exportDocumentLauncher;
    private String pendingExportJson;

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
        exportDocumentLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("application/json"),
                this::writeExport);
        ReminderNotifications.createChannel(this);
        bottomNavigation = findViewById(R.id.bottomNavigation);
        contentContainer = findViewById(R.id.contentContainer);
        settingsButton = findViewById(R.id.settingsButton);

        if (savedInstanceState != null) {
            selectedTab = savedInstanceState.getInt(STATE_SELECTED_TAB, R.id.nav_home);
            selectedLevel = savedInstanceState.getString(STATE_SELECTED_LEVEL);
            activeLessonId = savedInstanceState.getInt(STATE_ACTIVE_LESSON, -1);
        } else if (getIntent().hasExtra(EXTRA_PLACEMENT_LEVEL)) {
            selectedLevel = getIntent().getStringExtra(EXTRA_PLACEMENT_LEVEL);
            selectedTab = R.id.nav_lessons;
        }
        bottomNavigation.setOnItemSelectedListener(item -> {
            selectedTab = item.getItemId();
            updateLessonBackHandler();
            if (learnerReady) {
                showSelectedPage();
            }
            return true;
        });
        settingsButton.setOnClickListener(view ->
                startActivity(new Intent(this, SettingsActivity.class)));
        lessonBackCallback = new androidx.activity.OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                if (activeLessonId > 0) {
                    activeLessonId = -1;
                } else {
                    bottomNavigation.setSelectedItemId(R.id.nav_home);
                    return;
                }
                updateLessonBackHandler();
                renderLessonsPage();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, lessonBackCallback);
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
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                Learner learner = database.learnerDao().getById(learnerId);
                if (learner != null) {
                    try {
                        LessonContentSeeder.seedIfNeeded(database);
                        AdvancementTestSeeder.seedIfNeeded(database);
                    } catch (Exception seedException) {
                        lessonSeedFailed = true;
                        Log.e(TAG, "Could not seed built-in lessons.", seedException);
                    }
                    try {
                        StudyReminderPreference preference = database.studyReminderPreferenceDao()
                                .getByLearner(learnerId);
                        if (preference != null && preference.isEnabled()) {
                            ReminderScheduler.schedule(this, learnerId, preference.getHour(),
                                    preference.getMinute(), preference.getStudyDaysMask());
                        } else {
                            ReminderScheduler.cancel(this, learnerId);
                        }
                    } catch (Exception reminderException) {
                        Log.e(TAG, "Could not restore the study reminder schedule.",
                                reminderException);
                    }
                }
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (sessionManager.getCurrentLearnerId() != learnerId || learner == null) {
                        sessionManager.clearSession();
                        openLogin();
                        return;
                    }
                    if (TeacherAuthorization.canManageEducation(learner.getRole())) {
                        startActivity(new Intent(this, TeacherDashboardActivity.class));
                        finish();
                        return;
                    }
                    learnerName = learner.getName() == null ? "" : learner.getName().trim();
                    assignedLevel = learner.getLevel();
                    if (Learner.LEVEL_UNASSESSED.equals(assignedLevel)) {
                        startActivity(new Intent(this, PlacementIntroActivity.class));
                        finish();
                        return;
                    }
                    if (isLearningLevel(assignedLevel)) {
                        selectedLevel = assignedLevel;
                    }
                    learnerReady = true;
                    bottomNavigation.setEnabled(true);
                    settingsButton.setEnabled(true);
                    updateLessonBackHandler();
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
        outState.putString(STATE_SELECTED_LEVEL, selectedLevel);
        outState.putInt(STATE_ACTIVE_LESSON, activeLessonId);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent.hasExtra(EXTRA_PLACEMENT_LEVEL)) {
            selectedLevel = intent.getStringExtra(EXTRA_PLACEMENT_LEVEL);
            activeLessonId = -1;
            selectedTab = R.id.nav_lessons;
            if (bottomNavigation != null) {
                bottomNavigation.setSelectedItemId(selectedTab);
            }
            if (learnerReady) {
                renderLessonsPage();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (learnerReady && bottomNavigation != null) {
            int learnerId = sessionManager.getCurrentLearnerId();
            DatabaseExecutor.get().execute(() -> {
                try {
                    Learner learner = AppDatabase.getDatabase(getApplicationContext())
                            .learnerDao().getById(learnerId);
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed() || learner == null) {
                            return;
                        }
                        if (Learner.LEVEL_UNASSESSED.equals(learner.getLevel())) {
                            startActivity(new Intent(this, PlacementIntroActivity.class));
                            finish();
                            return;
                        }
                        if (isLearningLevel(learner.getLevel())
                                && !learner.getLevel().equals(assignedLevel)) {
                            assignedLevel = learner.getLevel();
                            selectedLevel = assignedLevel;
                            activeLessonId = -1;
                        }
                        showSelectedPage();
                    });
                } catch (Exception exception) {
                    Log.e(TAG, "Could not refresh learner progression.", exception);
                }
            });
        }
    }

    private static boolean isLearningLevel(String level) {
        for (String supported : LEARNING_LEVELS) {
            if (supported.equals(level)) {
                return true;
            }
        }
        return false;
    }

    private void showSelectedPage() {
        if (selectedTab == R.id.nav_lessons) {
            renderLessonsPage();
            return;
        }

        int layoutId;
        if (selectedTab == R.id.nav_progress) {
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
            View placementButton = page.findViewById(R.id.homePlacementButton);
            if (placementButton != null) {
                placementButton.setOnClickListener(view ->
                        startActivity(new Intent(this, PlacementIntroActivity.class)));
                loadPlacementSummary(page, placementButton);
            }
        } else if (selectedTab == R.id.nav_profile) {
            loadProfile(page);
        } else if (selectedTab == R.id.nav_progress) {
            loadProgress(page);
        } else if (selectedTab == R.id.nav_favorites) {
            loadFavorites(page);
        }
    }

    private void loadPlacementSummary(View page, View placementButton) {
        int learnerId = sessionManager.getCurrentLearnerId();
        if (learnerId <= 0) {
            return;
        }
        DatabaseExecutor.get().execute(() -> {
            try {
                PlacementTestResult result = AppDatabase.getDatabase(getApplicationContext())
                        .placementTestResultDao().getLatestByLearner(learnerId);
                if (result == null) {
                    return;
                }
                String weakestSkill = weakestSkill(result.getSkillScoresJson());
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || page.getParent() != contentContainer) {
                        return;
                    }
                    ((TextView) page.findViewById(R.id.homePlacementTitle)).setText(
                            getString(R.string.placement_home_personalized_title, result.getLevel()));
                    ((TextView) page.findViewById(R.id.homePlacementBody)).setText(
                            getString(R.string.placement_home_personalized_body,
                                    placementSkillLabel(weakestSkill)));
                    ((Button) placementButton).setText(R.string.placement_home_continue);
                    placementButton.setOnClickListener(view -> {
                        selectedLevel = result.getLevel();
                        selectedTab = R.id.nav_lessons;
                        bottomNavigation.setSelectedItemId(selectedTab);
                    });
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not load the learner placement recommendation.", exception);
            }
        });
    }

    private String weakestSkill(String scoresJson) throws JSONException {
        JSONObject scores = new JSONObject(scoresJson);
        String weakest = "Grammar";
        int lowestPercentage = Integer.MAX_VALUE;
        java.util.Iterator<String> names = scores.keys();
        while (names.hasNext()) {
            String name = names.next();
            JSONObject score = scores.getJSONObject(name);
            int percentage = Math.round(score.getInt("correct") * 100f / score.getInt("total"));
            if (percentage < lowestPercentage) {
                weakest = name;
                lowestPercentage = percentage;
            }
        }
        return weakest;
    }

    private String placementSkillLabel(String skill) {
        switch (skill) {
            case "Vocabulary":
                return getString(R.string.placement_skill_vocabulary);
            case "Reading":
                return getString(R.string.placement_skill_reading);
            case "Sentence structure":
                return getString(R.string.placement_skill_structure);
            case "Everyday English":
                return getString(R.string.placement_skill_everyday);
            default:
                return getString(R.string.placement_skill_grammar);
        }
    }

    private void updateLessonBackHandler() {
        if (lessonBackCallback != null) {
            lessonBackCallback.setEnabled(selectedTab == R.id.nav_lessons
                    && (selectedLevel != null || activeLessonId > 0));
        }
    }

    private void renderLessonsPage() {
        if (!isLearningLevel(assignedLevel)) {
            startActivity(new Intent(this, PlacementIntroActivity.class));
            finish();
            return;
        }
        selectedLevel = assignedLevel;
        int layoutId = activeLessonId > 0
                ? R.layout.page_lesson_detail
                : selectedLevel != null ? R.layout.page_level_lessons : R.layout.page_lessons;
        View page = LayoutInflater.from(this).inflate(layoutId, contentContainer, false);
        contentContainer.removeAllViews();
        contentContainer.addView(page);

        if (activeLessonId > 0) {
            loadLessonDetail(page, activeLessonId);
        } else if (selectedLevel != null) {
            renderLevelLessons(page, selectedLevel);
        } else {
            bindLevelSelection(page);
        }
    }

    private void bindLevelSelection(View page) {
        int[] levelCardIds = {R.id.levelA1, R.id.levelA2, R.id.levelB1, R.id.levelB2};
        for (int index = 0; index < LEARNING_LEVELS.length; index++) {
            String level = LEARNING_LEVELS[index];
            page.findViewById(levelCardIds[index]).setVisibility(
                    level.equals(assignedLevel) ? View.VISIBLE : View.GONE);
        }
    }

    private void renderLevelLessons(View page, String level) {
        TextView badge = page.findViewById(R.id.selectedLevelBadge);
        TextView title = page.findViewById(R.id.selectedLevelTitle);
        TextView description = page.findViewById(R.id.levelDescription);
        badge.setText(level);
        title.setText(levelTitle(level));
        description.setText(levelDescription(level));
        page.findViewById(R.id.levelBackButton).setOnClickListener(view ->
                bottomNavigation.setSelectedItemId(R.id.nav_home));

        ProgressBar loading = page.findViewById(R.id.lessonListLoading);
        View empty = page.findViewById(R.id.lessonListEmpty);
        TextView error = page.findViewById(R.id.lessonListError);
        View listScroll = page.findViewById(R.id.lessonListScroll);
        LinearLayout list = page.findViewById(R.id.lessonListContainer);
        View quizCard = page.findViewById(R.id.levelQuizCard);
        TextView quizStatus = page.findViewById(R.id.levelQuizStatus);
        View openQuizButton = page.findViewById(R.id.openLevelQuizButton);
        View advancementCard = page.findViewById(R.id.advancementCard);
        TextView advancementStatus = page.findViewById(R.id.advancementStatus);
        View advancementButton = page.findViewById(R.id.openAdvancementButton);
        TextView levelProgressText = page.findViewById(R.id.levelProgressText);
        ProgressBar levelProgressBar = page.findViewById(R.id.levelProgressBar);
        int learnerId = sessionManager.getCurrentLearnerId();

        if (lessonSeedFailed) {
            loading.setVisibility(View.GONE);
            error.setVisibility(View.VISIBLE);
            return;
        }
        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                Learner authenticatedLearner = database.learnerDao().getById(learnerId);
                if (authenticatedLearner == null
                        || !level.equals(authenticatedLearner.getLevel())) {
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed() && page.getParent() != null
                                && authenticatedLearner != null
                                && isLearningLevel(authenticatedLearner.getLevel())) {
                            assignedLevel = authenticatedLearner.getLevel();
                            selectedLevel = assignedLevel;
                            activeLessonId = -1;
                            renderLessonsPage();
                        }
                    });
                    return;
                }
                List<Lesson> lessons = database.lessonDao().getPublished(level, "en");
                LearnerLevelProgress currentLevelProgress =
                        LearningProgressionService.refreshLevelProgress(database, learnerId, level);
                AdvancementTest advancementTest = database.advancementTestDao()
                        .getForLevel(level);
                List<LessonProgress> progressRecords =
                        database.lessonProgressDao().getByLearner(learnerId);
                Quiz levelQuiz = null;
                for (Lesson lesson : lessons) {
                    for (Quiz quiz : database.quizDao().getByLesson(
                            lesson.getLessonId(), "en")) {
                        if ((level + " Level Check").equals(quiz.getTitle())) {
                            levelQuiz = quiz;
                            break;
                        }
                    }
                    if (levelQuiz != null) {
                        break;
                    }
                }
                List<QuizAttempt> quizAttempts = levelQuiz == null
                        ? new ArrayList<>()
                        : database.quizAttemptDao().getByLearnerAndQuiz(learnerId,
                        levelQuiz.getQuizId());
                Quiz selectedQuiz = levelQuiz;
                Map<Integer, LessonProgress> progressByLesson = new HashMap<>();
                for (LessonProgress progress : progressRecords) {
                    progressByLesson.put(progress.getLessonId(), progress);
                }

                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || page.getParent() == null) {
                        return;
                    }
                    loading.setVisibility(View.GONE);
                    levelProgressText.setText(getString(R.string.advancement_progress,
                            currentLevelProgress.getCompletedLessons(),
                            currentLevelProgress.getTotalRequiredLessons(),
                            currentLevelProgress.getCompletionPercentage(),
                            Math.max(0, currentLevelProgress.getTotalRequiredLessons()
                                    - currentLevelProgress.getCompletedLessons())));
                    levelProgressBar.setProgress(currentLevelProgress.getCompletionPercentage());
                    if (advancementTest != null) {
                        advancementCard.setVisibility(View.VISIBLE);
                        if (currentLevelProgress.isAdvancementTestPassed()) {
                            advancementStatus.setText("B2".equals(level)
                                    ? R.string.advancement_final : R.string.advancement_passed);
                            advancementButton.setVisibility(View.GONE);
                        } else if (currentLevelProgress.isAdvancementTestUnlocked()) {
                            advancementStatus.setText(R.string.advancement_ready);
                            advancementButton.setVisibility(View.VISIBLE);
                            advancementButton.setEnabled(true);
                            advancementButton.setOnClickListener(view -> startActivity(
                                    new Intent(this, AdvancementTestActivity.class)));
                        } else {
                            advancementStatus.setText(R.string.advancement_locked);
                            advancementButton.setVisibility(View.VISIBLE);
                            advancementButton.setEnabled(false);
                        }
                    }
                    if (selectedQuiz != null) {
                        quizCard.setVisibility(View.VISIBLE);
                        if (quizAttempts.isEmpty()) {
                            quizStatus.setText(R.string.quiz_not_attempted);
                        } else {
                            QuizAttempt latest = quizAttempts.get(0);
                            quizStatus.setText(getString(R.string.quiz_latest_result,
                                    latest.getScore(), quizAttempts.size()));
                        }
                        openQuizButton.setOnClickListener(view -> {
                            Intent intent = new Intent(this, PracticeActivity.class);
                            intent.putExtra(PracticeActivity.EXTRA_MODE,
                                    PracticeActivity.MODE_QUIZ);
                            intent.putExtra(PracticeActivity.EXTRA_QUIZ_ID,
                                    selectedQuiz.getQuizId());
                            intent.putExtra(PracticeActivity.EXTRA_LEVEL, level);
                            startActivity(intent);
                        });
                    }
                    if (lessons.isEmpty()) {
                        empty.setVisibility(View.VISIBLE);
                        return;
                    }
                    list.removeAllViews();
                    for (Lesson lesson : lessons) {
                        LessonProgress progress = progressByLesson.get(lesson.getLessonId());
                        View item = LayoutInflater.from(this)
                                .inflate(R.layout.item_lesson, list, false);
                        TextView lessonTitle = item.findViewById(R.id.lessonItemTitle);
                        TextView lessonDescription =
                                item.findViewById(R.id.lessonItemDescription);
                        TextView lessonLevel = item.findViewById(R.id.lessonItemLevel);
                        TextView lessonStatus = item.findViewById(R.id.lessonItemStatus);
                        lessonTitle.setText(lesson.getTitle());
                        lessonDescription.setText(lesson.getDescription());
                        lessonLevel.setText(getString(R.string.lesson_status_level, lesson.getLevel()));
                        if (progress != null && progress.isCompleted()) {
                            lessonStatus.setText(R.string.lesson_status_completed);
                        } else if (progress != null) {
                            lessonStatus.setText(R.string.lesson_status_in_progress);
                        } else {
                            lessonStatus.setText(R.string.lesson_status_not_started);
                        }
                        item.setOnClickListener(view -> {
                            activeLessonId = lesson.getLessonId();
                            updateLessonBackHandler();
                            renderLessonsPage();
                        });
                        list.addView(item);
                    }
                    listScroll.setVisibility(View.VISIBLE);
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not load lessons for level " + level + ".", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed() && page.getParent() != null) {
                        loading.setVisibility(View.GONE);
                        error.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    private void loadLessonDetail(View page, int lessonId) {
        ImageButton backButton = page.findViewById(R.id.detailBackButton);
        backButton.setOnClickListener(view -> {
            activeLessonId = -1;
            updateLessonBackHandler();
            renderLessonsPage();
        });
        ProgressBar loading = page.findViewById(R.id.lessonDetailLoading);
        View error = page.findViewById(R.id.lessonDetailError);
        View detailScroll = page.findViewById(R.id.lessonDetailScroll);
        int learnerId = sessionManager.getCurrentLearnerId();

        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                Lesson lesson = database.lessonDao().getById(lessonId);
                Learner learner = database.learnerDao().getById(learnerId);
                if (lesson == null || learner == null || !lesson.isPublished()
                        || !lesson.getLevel().equals(learner.getLevel())) {
                    runOnUiThread(() -> showLessonDetailError(page, loading, detailScroll, error));
                    return;
                }
                List<Vocabulary> vocabulary = database.vocabularyDao().getByLesson(lessonId);
                List<Integer> vocabularyIds = new ArrayList<>();
                for (Vocabulary word : vocabulary) {
                    vocabularyIds.add(word.getVocabularyId());
                }
                List<Integer> savedVocabularyIds = vocabularyIds.isEmpty()
                        ? new ArrayList<>()
                        : database.favoriteDao().getVocabularyIdsByLearner(learnerId,
                        vocabularyIds);
                List<Exercise> exercises = database.exerciseDao().getByLesson(lessonId);
                List<Integer> exerciseIds = new ArrayList<>();
                for (Exercise exercise : exercises) {
                    exerciseIds.add(exercise.getExerciseId());
                }
                List<ExerciseAttempt> exerciseAttempts = exerciseIds.isEmpty()
                        ? new ArrayList<>()
                        : database.exerciseAttemptDao().getForExercises(learnerId, exerciseIds);
                LessonProgress progress =
                        database.lessonProgressDao().getForLesson(learnerId, lessonId);
                if (progress == null) {
                    long now = System.currentTimeMillis();
                    database.lessonProgressDao().save(
                            new LessonProgress(0, learnerId, lessonId, false, now, null));
                    progress = database.lessonProgressDao().getForLesson(learnerId, lessonId);
                } else if (!progress.isCompleted()) {
                    database.lessonProgressDao().save(new LessonProgress(
                            progress.getProgressId(), learnerId, lessonId, false,
                            System.currentTimeMillis(), null));
                }
                LessonProgress loadedProgress = progress;
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || page.getParent() == null) {
                        return;
                    }
                    loading.setVisibility(View.GONE);
                    detailScroll.setVisibility(View.VISIBLE);
                    bindLessonContent(page, lesson, vocabulary, loadedProgress,
                            exercises, exerciseAttempts, new HashSet<>(savedVocabularyIds));
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not load lesson details.", exception);
                runOnUiThread(() -> showLessonDetailError(page, loading, detailScroll, error));
            }
        });
    }

    private void bindLessonContent(View page, Lesson lesson, List<Vocabulary> vocabulary,
                                   LessonProgress progress, List<Exercise> exercises,
                                   List<ExerciseAttempt> exerciseAttempts,
                                   Set<Integer> favoriteVocabularyIds) {
        ((TextView) page.findViewById(R.id.detailTitle)).setText(lesson.getTitle());
        ((TextView) page.findViewById(R.id.detailDescription)).setText(lesson.getDescription());
        ((TextView) page.findViewById(R.id.detailLevelLabel)).setText(lesson.getLevel());

        LinearLayout examples = page.findViewById(R.id.detailExamples);
        TextView explanation = page.findViewById(R.id.detailExplanation);
        try {
            String rawContent = lesson.getContent();
            JSONObject content = new JSONObject(rawContent == null ? "{}" : rawContent);
            explanation.setText(content.optString("explanation",
                    getString(R.string.lesson_content_invalid)));
            JSONArray exampleArray = content.optJSONArray("examples");
            if (exampleArray != null) {
                for (int index = 0; index < exampleArray.length(); index++) {
                    JSONObject example = exampleArray.optJSONObject(index);
                    if (example == null) {
                        continue;
                    }
                    View exampleView = LayoutInflater.from(this)
                            .inflate(R.layout.item_lesson_example, examples, false);
                    ((TextView) exampleView.findViewById(R.id.exampleEnglish))
                            .setText(example.optString("english"));
                    String arabic = example.optString("arabic");
                    ((TextView) exampleView.findViewById(R.id.exampleArabic)).setText(
                            arabic.isEmpty() ? getString(R.string.lesson_example_arabic_missing)
                                    : arabic);
                    examples.addView(exampleView);
                }
            }
        } catch (JSONException exception) {
            Log.w(TAG, "Lesson content is not in the structured format.", exception);
            explanation.setText(lesson.getContent() == null || lesson.getContent().trim().isEmpty()
                    ? getString(R.string.lesson_content_invalid) : lesson.getContent());
        }

        LinearLayout vocabularyList = page.findViewById(R.id.detailVocabulary);
        TextView vocabularyEmpty = page.findViewById(R.id.detailVocabularyEmpty);
        for (Vocabulary word : vocabulary) {
            View wordView = LayoutInflater.from(this)
                    .inflate(R.layout.item_lesson_vocabulary, vocabularyList, false);
            ((TextView) wordView.findViewById(R.id.vocabularyEnglish)).setText(word.getWord());
            ((TextView) wordView.findViewById(R.id.vocabularyArabic)).setText(word.getTranslation());
            TextView pronunciation = wordView.findViewById(R.id.vocabularyPronunciation);
            String pronunciationText = word.getPronunciation();
            if (pronunciationText == null || pronunciationText.trim().isEmpty()) {
                pronunciation.setVisibility(View.GONE);
            } else {
                pronunciation.setText(getString(R.string.lesson_vocabulary_pronunciation,
                        pronunciationText));
            }
            String example = word.getExample();
            TextView exampleText = wordView.findViewById(R.id.vocabularyExample);
            if (example == null || example.trim().isEmpty()) {
                exampleText.setVisibility(View.GONE);
            } else {
                exampleText.setText(example);
            }
            Button favoriteButton = wordView.findViewById(R.id.vocabularyFavoriteButton);
            updateFavoriteButton(favoriteButton,
                    favoriteVocabularyIds.contains(word.getVocabularyId()));
            favoriteButton.setOnClickListener(view -> toggleFavorite(
                    word, favoriteButton, favoriteVocabularyIds));
            vocabularyList.addView(wordView);
        }
        vocabularyEmpty.setVisibility(vocabulary.isEmpty() ? View.VISIBLE : View.GONE);

        TextView exerciseStatus = page.findViewById(R.id.detailExerciseStatus);
        Button startExercises = page.findViewById(R.id.startExercisesButton);
        if (exercises.isEmpty()) {
            exerciseStatus.setText(R.string.exercises_empty);
            startExercises.setEnabled(false);
        } else {
            exerciseStatus.setText(getString(R.string.exercise_completion_status,
                    exerciseAttempts.size(), exercises.size()));
            startExercises.setEnabled(true);
            startExercises.setOnClickListener(view -> {
                Intent intent = new Intent(this, PracticeActivity.class);
                intent.putExtra(PracticeActivity.EXTRA_MODE, PracticeActivity.MODE_EXERCISES);
                intent.putExtra(PracticeActivity.EXTRA_LESSON_ID, lesson.getLessonId());
                intent.putExtra(PracticeActivity.EXTRA_LESSON_TITLE, lesson.getTitle());
                intent.putExtra(PracticeActivity.EXTRA_LEVEL, lesson.getLevel());
                startActivity(intent);
            });
        }

        TextView completionLabel = page.findViewById(R.id.detailCompletionLabel);
        Button completeButton = page.findViewById(R.id.completeLessonButton);
        boolean completed = progress != null && progress.isCompleted();
        completionLabel.setText(completed ? R.string.lesson_status_completed
                : R.string.lesson_status_in_progress);
        completeButton.setText(completed ? R.string.lesson_already_completed
                : R.string.mark_lesson_complete);
        completeButton.setEnabled(!completed);
        completeButton.setOnClickListener(view -> completeLesson(
                page, lesson.getLessonId(), completionLabel, completeButton));
    }

    private void completeLesson(View page, int lessonId, TextView completionLabel,
                                Button completeButton) {
        completeButton.setEnabled(false);
        DatabaseExecutor.get().execute(() -> {
            try {
                int learnerId = sessionManager.getCurrentLearnerId();
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                LessonProgress progress =
                        database.lessonProgressDao().getForLesson(learnerId, lessonId);
                long now = System.currentTimeMillis();
                int progressId = progress == null ? 0 : progress.getProgressId();
                Long completedAt = progress != null && progress.getCompletedAt() != null
                        ? progress.getCompletedAt() : now;
                database.lessonProgressDao().save(new LessonProgress(
                        progressId, learnerId, lessonId, true, now, completedAt));
                Learner learner = database.learnerDao().getById(learnerId);
                if (learner != null && isLearningLevel(learner.getLevel())) {
                    LearningProgressionService.refreshLevelProgress(
                            database, learnerId, learner.getLevel());
                }
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || page.getParent() == null) {
                        return;
                    }
                    completionLabel.setText(R.string.lesson_status_completed);
                    completeButton.setText(R.string.lesson_already_completed);
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not save lesson completion.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed() && page.getParent() != null) {
                        completeButton.setEnabled(true);
                        android.widget.Toast.makeText(this, R.string.lesson_complete_error,
                                android.widget.Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void showLessonDetailError(View page, ProgressBar loading, View detailScroll,
                                       View error) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed() || page.getParent() == null) {
                return;
            }
            loading.setVisibility(View.GONE);
            detailScroll.setVisibility(View.GONE);
            error.setVisibility(View.VISIBLE);
        });
    }

    private String levelTitle(String level) {
        switch (level) {
            case "A1":
                return getString(R.string.level_a1_title);
            case "A2":
                return getString(R.string.level_a2_title);
            case "B1":
                return getString(R.string.level_b1_title);
            default:
                return getString(R.string.level_b2_title);
        }
    }

    private String levelDescription(String level) {
        switch (level) {
            case "A1":
                return getString(R.string.level_a1_description);
            case "A2":
                return getString(R.string.level_a2_description);
            case "B1":
                return getString(R.string.level_b1_description);
            default:
                return getString(R.string.level_b2_description);
        }
    }

    private void loadProgress(View page) {
        ProgressBar loading = page.findViewById(R.id.progressLoading);
        View content = page.findViewById(R.id.progressContent);
        TextView error = page.findViewById(R.id.progressError);
        loading.setVisibility(View.VISIBLE);
        content.setVisibility(View.GONE);
        error.setVisibility(View.GONE);
        int learnerId = sessionManager.getCurrentLearnerId();

        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                List<Lesson> lessons = new ArrayList<>();
                for (String level : LEARNING_LEVELS) {
                    lessons.addAll(database.lessonDao().getPublished(level, "en"));
                }
                List<LessonProgress> progress =
                        database.lessonProgressDao().getByLearner(learnerId);
                List<Exercise> exercises = new ArrayList<>();
                List<Quiz> quizzes = new ArrayList<>();
                Map<Integer, Quiz> quizzesById = new HashMap<>();
                for (Lesson lesson : lessons) {
                    exercises.addAll(database.exerciseDao().getByLesson(lesson.getLessonId()));
                    for (Quiz quiz : database.quizDao().getByLesson(
                            lesson.getLessonId(), "en")) {
                        if (!quizzesById.containsKey(quiz.getQuizId())) {
                            quizzesById.put(quiz.getQuizId(), quiz);
                            quizzes.add(quiz);
                        }
                    }
                }
                LearningProgressSummary summary = LearningProgressSummary.calculate(
                        lessons, progress, exercises,
                        database.exerciseAttemptDao().getByLearner(learnerId),
                        quizzes, database.quizAttemptDao().getByLearner(learnerId));
                String performanceFeedback = LearningProgressionService.performanceFeedback(
                        database.learnerPerformanceHistoryDao().getRecentForLevel(
                                learnerId, assignedLevel, 6));
                boolean reassessmentRecommended =
                        LearningProgressionService.shouldOfferReassessment(
                                database.learnerPerformanceHistoryDao().getRecentForLevel(
                                        learnerId, assignedLevel, 3));
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || page.getParent() == null) {
                        return;
                    }
                    loading.setVisibility(View.GONE);
                    bindProgressSummary(page, summary);
                    ((TextView) page.findViewById(R.id.progressPerformanceFeedback))
                            .setText(getString(R.string.performance_feedback_format,
                                    getString(performanceLabel(performanceFeedback))));
                    View reassessmentButton =
                            page.findViewById(R.id.progressReassessmentButton);
                    reassessmentButton.setVisibility(reassessmentRecommended
                            ? View.VISIBLE : View.GONE);
                    reassessmentButton.setOnClickListener(view ->
                            new AlertDialog.Builder(this)
                                    .setTitle(R.string.reassessment_confirm_title)
                                    .setMessage(R.string.reassessment_offer_message)
                                    .setPositiveButton(R.string.dialog_ok, (dialog, which) -> {
                                        Intent intent = new Intent(this,
                                                PlacementTestActivity.class);
                                        intent.putExtra(
                                                PlacementTestActivity.EXTRA_REASSESSMENT, true);
                                        startActivity(intent);
                                    })
                                    .setNegativeButton(R.string.dialog_cancel, null)
                                    .show());
                    content.setVisibility(View.VISIBLE);
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not load learning progress.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed() && page.getParent() != null) {
                        loading.setVisibility(View.GONE);
                        content.setVisibility(View.GONE);
                        error.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    private int performanceLabel(String feedback) {
        switch (feedback) {
            case "IMPROVING":
                return R.string.performance_improving;
            case "REVISION":
                return R.string.performance_revision;
            case "STRONG":
                return R.string.performance_strong;
            case "READY":
                return R.string.performance_ready;
            default:
                return R.string.performance_stable;
        }
    }

    private void bindProgressSummary(View page, LearningProgressSummary summary) {
        ((TextView) page.findViewById(R.id.progressCompletedCount))
                .setText(String.valueOf(summary.getCompletedLessons()));
        ((TextView) page.findViewById(R.id.progressExerciseCount))
                .setText(String.valueOf(summary.getCompletedExercises()));
        ((TextView) page.findViewById(R.id.progressQuizAttempts))
                .setText(String.valueOf(summary.getQuizAttempts()));
        TextView average = page.findViewById(R.id.progressQuizAverage);
        average.setText(summary.hasQuizScores()
                ? getString(R.string.progress_score_percentage, summary.getAverageQuizScore())
                : getString(R.string.progress_score_unavailable));
        ((TextView) page.findViewById(R.id.progressOverallPercentage)).setText(
                getString(R.string.progress_overall_percentage, summary.getOverallPercentage()));
        ((TextView) page.findViewById(R.id.progressOverallCount)).setText(getString(
                R.string.progress_overall_count, summary.getCompletedLessons(),
                summary.getTotalLessons(), summary.getRemainingLessons()));
        ((ProgressBar) page.findViewById(R.id.progressOverallBar))
                .setProgress(summary.getOverallPercentage());

        LinearLayout levelList = page.findViewById(R.id.progressLevelList);
        levelList.removeAllViews();
        for (String level : LEARNING_LEVELS) {
            LearningProgressSummary.LevelProgress levelProgress =
                    summary.getLevelProgress(level);
            View row = LayoutInflater.from(this)
                    .inflate(R.layout.item_progress_level, levelList, false);
            ((TextView) row.findViewById(R.id.progressLevelName)).setText(
                    getString(R.string.progress_level_name, levelTitle(level), level));
            ((TextView) row.findViewById(R.id.progressLevelPercentage)).setText(
                    getString(R.string.progress_overall_percentage,
                            levelProgress.getPercentage()));
            ((ProgressBar) row.findViewById(R.id.progressLevelBar))
                    .setProgress(levelProgress.getPercentage());
            ((TextView) row.findViewById(R.id.progressLevelCount)).setText(getString(
                    R.string.progress_level_count, levelProgress.getCompleted(),
                    levelProgress.getTotal(), levelProgress.getRemaining()));
            levelList.addView(row);
        }

        LinearLayout activityList = page.findViewById(R.id.progressActivityList);
        TextView activityEmpty = page.findViewById(R.id.progressActivityEmpty);
        activityList.removeAllViews();
        DateFormat dateFormat = DateFormat.getDateTimeInstance(
                DateFormat.MEDIUM, DateFormat.SHORT,
                Locale.forLanguageTag(AppLanguage.getSavedLanguage(this)));
        for (LearningProgressSummary.RecentActivity activity : summary.getRecentActivities()) {
            View row = LayoutInflater.from(this)
                    .inflate(R.layout.item_progress_activity, activityList, false);
            ((TextView) row.findViewById(R.id.activityTitle))
                    .setText(formatActivityTitle(activity));
            ((TextView) row.findViewById(R.id.activityTimestamp)).setText(
                    dateFormat.format(new Date(activity.getTimestamp())));
            activityList.addView(row);
        }
        activityEmpty.setVisibility(summary.getRecentActivities().isEmpty()
                ? View.VISIBLE : View.GONE);
    }

    private String formatActivityTitle(LearningProgressSummary.RecentActivity activity) {
        int resource;
        switch (activity.getType()) {
            case LearningProgressSummary.ACTIVITY_LESSON_COMPLETED:
                resource = R.string.activity_lesson_completed;
                break;
            case LearningProgressSummary.ACTIVITY_LESSON_OPENED:
                resource = R.string.activity_lesson_opened;
                break;
            case LearningProgressSummary.ACTIVITY_EXERCISE_ANSWERED:
                resource = R.string.activity_exercise_answered;
                break;
            case LearningProgressSummary.ACTIVITY_QUIZ_COMPLETED:
                resource = R.string.activity_quiz_completed;
                break;
            default:
                throw new IllegalStateException("Unknown learning activity type.");
        }
        return getString(resource, activity.getTitle());
    }

    private void loadFavorites(View page) {
        View emptyState = page.findViewById(R.id.favoritesEmptyState);
        LinearLayout favoritesList = page.findViewById(R.id.favoritesList);
        ProgressBar loading = page.findViewById(R.id.favoritesLoading);
        View content = page.findViewById(R.id.favoritesContent);
        TextView error = page.findViewById(R.id.favoritesError);
        loading.setVisibility(View.VISIBLE);
        content.setVisibility(View.GONE);
        error.setVisibility(View.GONE);
        int learnerId = sessionManager.getCurrentLearnerId();

        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                List<Favorite> savedFavorites =
                        database.favoriteDao().getByLearner(learnerId);
                List<FavoriteVocabularyItem> favorites = new ArrayList<>();
                for (Favorite favorite : savedFavorites) {
                    Vocabulary word = database.vocabularyDao()
                            .getById(favorite.getVocabularyId());
                    if (word != null) {
                        Lesson lesson = database.lessonDao().getById(word.getLessonId());
                        if (lesson != null) {
                            favorites.add(new FavoriteVocabularyItem(favorite, word, lesson));
                        }
                    }
                }
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || page.getParent() == null) {
                        return;
                    }
                    favoritesList.removeAllViews();
                    loading.setVisibility(View.GONE);
                    content.setVisibility(View.VISIBLE);
                    for (FavoriteVocabularyItem favorite : favorites) {
                        View item = LayoutInflater.from(this)
                                .inflate(R.layout.item_favorite, favoritesList, false);
                        TextView wordText = item.findViewById(R.id.favoriteWord);
                        TextView translationText = item.findViewById(R.id.favoriteTranslation);
                        TextView lessonText = item.findViewById(R.id.favoriteLesson);
                        wordText.setText(favorite.vocabulary.getWord());
                        translationText.setText(favorite.vocabulary.getTranslation());
                        lessonText.setText(getString(R.string.favorite_details_lesson,
                                favorite.lesson.getTitle()));
                        item.findViewById(R.id.favoriteCard).setOnClickListener(view ->
                                showFavoriteDetails(favorite));
                        item.findViewById(R.id.favoriteRemoveButton).setOnClickListener(view ->
                                removeFavorite(favorite, page));
                        favoritesList.addView(item);
                    }
                    emptyState.setVisibility(favorites.isEmpty() ? View.VISIBLE : View.GONE);
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not load favorite vocabulary.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed() && page.getParent() != null) {
                        loading.setVisibility(View.GONE);
                        content.setVisibility(View.GONE);
                        emptyState.setVisibility(View.GONE);
                        error.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    private void updateFavoriteButton(Button button, boolean isSaved) {
        button.setText(isSaved ? R.string.favorite_saved : R.string.favorite_add);
        button.setContentDescription(getString(isSaved
                ? R.string.favorite_remove : R.string.favorite_add));
    }

    private void toggleFavorite(Vocabulary vocabulary, Button button,
                                Set<Integer> favoriteVocabularyIds) {
        boolean wasSaved = favoriteVocabularyIds.contains(vocabulary.getVocabularyId());
        button.setEnabled(false);
        DatabaseExecutor.get().execute(() -> {
            try {
                int learnerId = sessionManager.getCurrentLearnerId();
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                if (wasSaved) {
                    database.favoriteDao().remove(learnerId, vocabulary.getVocabularyId());
                } else {
                    database.favoriteDao().insert(new Favorite(0, learnerId,
                            vocabulary.getVocabularyId(), System.currentTimeMillis()));
                }
                boolean isSaved = database.favoriteDao().isFavorite(
                        learnerId, vocabulary.getVocabularyId());
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || !button.isAttachedToWindow()) {
                        return;
                    }
                    if (isSaved) {
                        favoriteVocabularyIds.add(vocabulary.getVocabularyId());
                    } else {
                        favoriteVocabularyIds.remove(vocabulary.getVocabularyId());
                    }
                    updateFavoriteButton(button, isSaved);
                    button.setEnabled(true);
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not update vocabulary favorite.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed() && button.isAttachedToWindow()) {
                        button.setEnabled(true);
                        android.widget.Toast.makeText(this,
                                wasSaved ? R.string.favorite_remove_error
                                        : R.string.favorite_add_error,
                                android.widget.Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void removeFavorite(FavoriteVocabularyItem favorite, View page) {
        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase.getDatabase(getApplicationContext()).favoriteDao().remove(
                        favorite.favorite.getLearnerId(),
                        favorite.favorite.getVocabularyId());
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed() && page.getParent() != null) {
                        loadFavorites(page);
                    }
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not remove vocabulary favorite.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        android.widget.Toast.makeText(this, R.string.favorite_remove_error,
                                android.widget.Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void showFavoriteDetails(FavoriteVocabularyItem favorite) {
        Vocabulary word = favorite.vocabulary;
        StringBuilder details = new StringBuilder(word.getTranslation());
        details.append("\n\n").append(getString(R.string.favorite_details_lesson,
                favorite.lesson.getTitle()));
        if (word.getPronunciation() != null && !word.getPronunciation().trim().isEmpty()) {
            details.append("\n").append(getString(R.string.favorite_details_pronunciation,
                    word.getPronunciation()));
        }
        if (word.getExample() != null && !word.getExample().trim().isEmpty()) {
            details.append("\n\n").append(word.getExample());
        }
        new AlertDialog.Builder(this)
                .setTitle(word.getWord())
                .setMessage(details.toString())
                .setPositiveButton(R.string.favorite_open_lesson, (dialog, which) -> {
                    if (favorite.lesson.getLevel().equals(assignedLevel)) {
                        selectedLevel = assignedLevel;
                        activeLessonId = favorite.lesson.getLessonId();
                        updateLessonBackHandler();
                        bottomNavigation.setSelectedItemId(R.id.nav_lessons);
                    } else {
                        Toast.makeText(this, R.string.favorite_previous_level,
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private static final class FavoriteVocabularyItem {
        private final Favorite favorite;
        private final Vocabulary vocabulary;
        private final Lesson lesson;

        private FavoriteVocabularyItem(Favorite favorite, Vocabulary vocabulary, Lesson lesson) {
            this.favorite = favorite;
            this.vocabulary = vocabulary;
            this.lesson = lesson;
        }
    }

    private void loadProfile(View page) {
        TextView name = page.findViewById(R.id.profileName);
        TextView email = page.findViewById(R.id.profileEmail);
        TextView age = page.findViewById(R.id.profileAge);
        TextView level = page.findViewById(R.id.profileLevel);
        TextView language = page.findViewById(R.id.profileLanguage);
        TextView error = page.findViewById(R.id.profileError);
        View editButton = page.findViewById(R.id.profileEditButton);
        View historyButton = page.findViewById(R.id.profileHistoryButton);
        View exportButton = page.findViewById(R.id.profileExportButton);
        int learnerId = sessionManager.getCurrentLearnerId();

        DatabaseExecutor.get().execute(() -> {
            try {
                Learner learner = AppDatabase.getDatabase(getApplicationContext())
                        .learnerDao()
                        .getById(learnerId);
                List<LearnerLevelHistory> history = AppDatabase
                        .getDatabase(getApplicationContext()).learnerLevelHistoryDao()
                        .getByLearner(learnerId);
                List<LearnerLevelProgress> levelProgress = AppDatabase
                        .getDatabase(getApplicationContext()).learnerLevelProgressDao()
                        .getByLearner(learnerId);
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
                    ((TextView) page.findViewById(R.id.profileRegistrationDate)).setText(
                            getString(R.string.profile_registration_date,
                                    DateFormat.getDateInstance(DateFormat.MEDIUM,
                                            Locale.forLanguageTag(
                                                    AppLanguage.getSavedLanguage(this)))
                                            .format(new Date(learner.getCreatedAt()))));
                    if (Learner.LEVEL_UNASSESSED.equals(learner.getLevel())) {
                        level.setText(R.string.profile_level_unassessed);
                    } else {
                        level.setText(learner.getLevel());
                    }
                    String appLanguage = AppLanguage.getSavedLanguage(this);
                    language.setText(AppLanguage.ARABIC.equals(appLanguage)
                            ? R.string.language_arabic : R.string.language_english);
                    editButton.setOnClickListener(view -> showProfileEditor(learner));
                    historyButton.setOnClickListener(view ->
                            showLevelHistory(history, levelProgress));
                    exportButton.setOnClickListener(view -> exportLearnerData());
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

    private void showProfileEditor(Learner learner) {
                LinearLayout form = new LinearLayout(this);
                form.setOrientation(LinearLayout.VERTICAL);
                int horizontalPadding = Math.round(24 * getResources().getDisplayMetrics().density);
                form.setPadding(horizontalPadding, 0, horizontalPadding, 0);

                EditText nameInput = new EditText(this);
                nameInput.setSingleLine(true);
                nameInput.setHint(R.string.full_name);
                nameInput.setText(learner.getName());
                form.addView(nameInput);

                EditText ageInput = new EditText(this);
                ageInput.setSingleLine(true);
                ageInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
                ageInput.setHint(R.string.age);
                ageInput.setText(String.valueOf(learner.getAge()));
                form.addView(ageInput);

                Spinner languageInput = new Spinner(this);
                languageInput.setAdapter(new android.widget.ArrayAdapter<>(
                        this, android.R.layout.simple_spinner_dropdown_item,
                        getResources().getStringArray(R.array.app_languages)));
                languageInput.setSelection(AppLanguage.ARABIC.equals(
                        AppLanguage.getSavedLanguage(this)) ? 1 : 0);
                form.addView(languageInput);

                AlertDialog dialog = new AlertDialog.Builder(this)
                        .setTitle(R.string.profile_edit)
                        .setView(form)
                        .setNegativeButton(R.string.dialog_cancel, null)
                        .setPositiveButton(R.string.profile_save, null)
                        .create();
                dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(view -> {
                            String updatedName = nameInput.getText().toString().trim();
                            String ageText = ageInput.getText().toString().trim();
                            int updatedAge;
                            try {
                                updatedAge = Integer.parseInt(ageText);
                            } catch (NumberFormatException exception) {
                                ageInput.setError(getString(R.string.invalid_age_error));
                                return;
                            }
                            if (updatedName.length() < 2 || updatedName.length() > 80) {
                                nameInput.setError(getString(R.string.profile_name_invalid));
                                return;
                            }
                            if (updatedAge < 5 || updatedAge > 120) {
                                ageInput.setError(getString(R.string.invalid_age_error));
                                return;
                            }
                            String languageTag = languageInput.getSelectedItemPosition() == 1
                                    ? AppLanguage.ARABIC : AppLanguage.ENGLISH;
                            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
                            DatabaseExecutor.get().execute(() -> {
                                try {
                                    AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                                    Learner current = database.learnerDao().getById(
                                            sessionManager.getCurrentLearnerId());
                                    if (current == null || current.getLearnerId() != learner.getLearnerId()) {
                                        throw new IllegalStateException("Profile is no longer available.");
                                    }
                                    Learner updated = new Learner(current.getLearnerId(), updatedName,
                                            updatedAge, current.getLevel(), current.getEmail(),
                                            current.getPasswordHash(), current.getPasswordSalt(),
                                            current.getRole(), languageTag, current.getCreatedAt());
                                    if (database.learnerDao().update(updated) != 1) {
                                        throw new IllegalStateException("Profile update did not succeed.");
                                    }
                                    runOnUiThread(() -> {
                                        if (!isFinishing() && !isDestroyed()) {
                                            dialog.dismiss();
                                            AppLanguage.setLanguage(this, languageTag);
                                            learnerName = updatedName;
                                            showSelectedPage();
                                            Toast.makeText(this, R.string.profile_saved,
                                                    Toast.LENGTH_SHORT).show();
                                        }
                                    });
                                } catch (Exception exception) {
                                    Log.e(TAG, "Could not update learner profile.", exception);
                                    runOnUiThread(() -> {
                                        if (!isFinishing() && !isDestroyed()) {
                                            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                                            Toast.makeText(this, R.string.profile_load_error,
                                                    Toast.LENGTH_LONG).show();
                                        }
                                    });
                                }
                            });
                        }));
                dialog.show();
            }

    private void showLevelHistory(List<LearnerLevelHistory> history,
                                  List<LearnerLevelProgress> levelProgress) {
                StringBuilder message = new StringBuilder();
                StringBuilder completedLevels = new StringBuilder();
                for (LearnerLevelProgress progress : levelProgress) {
                    if (progress.isAdvancementTestPassed()) {
                        if (completedLevels.length() > 0) {
                            completedLevels.append(", ");
                        }
                        completedLevels.append(progress.getLevel());
                    }
                }
                message.append(getString(R.string.profile_completed_levels,
                        completedLevels.length() == 0 ? getString(R.string.profile_history_empty)
                                : completedLevels.toString()));
                for (LearnerLevelHistory entry : history) {
                    String previous = entry.getPreviousLevel() == null
                            ? getString(R.string.profile_level_unassessed) : entry.getPreviousLevel();
                    String changedAt = DateFormat.getDateTimeInstance(DateFormat.MEDIUM,
                            DateFormat.SHORT,
                            Locale.forLanguageTag(AppLanguage.getSavedLanguage(this)))
                            .format(new Date(entry.getChangedAt()));
                    message.append("\n\n").append(getString(R.string.profile_level_history_entry,
                            previous, entry.getNewLevel(), changedAt));
                }
                new AlertDialog.Builder(this)
                        .setTitle(R.string.profile_history)
                        .setMessage(message.toString())
                        .setPositiveButton(R.string.dialog_ok, null)
                        .show();
            }

    private void exportLearnerData() {
                int learnerId = sessionManager.getCurrentLearnerId();
                if (learnerId <= 0) {
                    Toast.makeText(this, R.string.profile_export_error, Toast.LENGTH_LONG).show();
                    return;
                }
                DatabaseExecutor.get().execute(() -> {
                    try {
                        AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                        Learner learner = database.learnerDao().getById(learnerId);
                        if (learner == null) {
                            throw new IllegalStateException("Learner account no longer exists.");
                        }
                        JSONObject export = new JSONObject();
                        export.put("formatVersion", 1);
                        JSONObject profile = new JSONObject();
                        profile.put("name", learner.getName());
                        profile.put("age", learner.getAge());
                        profile.put("level", learner.getLevel());
                        profile.put("preferredLanguage", learner.getPreferredLanguage());
                        profile.put("registeredAt", learner.getCreatedAt());
                        export.put("learner", profile);

                        JSONArray levelProgress = new JSONArray();
                        for (LearnerLevelProgress item :
                                database.learnerLevelProgressDao().getByLearner(learnerId)) {
                            JSONObject row = new JSONObject();
                            row.put("level", item.getLevel());
                            row.put("totalLessons", item.getTotalRequiredLessons());
                            row.put("completedLessons", item.getCompletedLessons());
                            row.put("completionPercentage", item.getCompletionPercentage());
                            row.put("advancementTestPassed", item.isAdvancementTestPassed());
                            row.put("bestAdvancementScore", item.getBestAdvancementScore());
                            row.put("status", item.getStatus());
                            row.put("startedAt", item.getStartedAt());
                            row.put("completedAt", item.getCompletedAt());
                            levelProgress.put(row);
                        }
                        export.put("levelProgress", levelProgress);

                        JSONArray levelHistory = new JSONArray();
                        for (LearnerLevelHistory item :
                                database.learnerLevelHistoryDao().getByLearner(learnerId)) {
                            JSONObject row = new JSONObject();
                            row.put("previousLevel", item.getPreviousLevel());
                            row.put("newLevel", item.getNewLevel());
                            row.put("changeType", item.getChangeType());
                            row.put("score", item.getScore());
                            row.put("changedAt", item.getChangedAt());
                            levelHistory.put(row);
                        }
                        export.put("levelHistory", levelHistory);

                        JSONArray placements = new JSONArray();
                        for (PlacementTestResult item :
                                database.placementTestResultDao().getByLearner(learnerId)) {
                            JSONObject row = new JSONObject();
                            row.put("level", item.getLevel());
                            row.put("score", item.getTotalCount() == 0 ? 0
                                    : Math.round(item.getCorrectCount() * 100f / item.getTotalCount()));
                            row.put("completedAt", item.getCompletedAt());
                            placements.put(row);
                        }
                        export.put("placementAttempts", placements);

                        JSONArray quizzes = new JSONArray();
                        for (QuizAttempt item : database.quizAttemptDao().getByLearner(learnerId)) {
                            JSONObject row = new JSONObject();
                            row.put("quizId", item.getQuizId());
                            row.put("score", item.getScore());
                            row.put("correctAnswers", item.getCorrectAnswers());
                            row.put("totalQuestions", item.getTotalQuestions());
                            row.put("completedAt", item.getCompletedAt());
                            quizzes.put(row);
                        }
                        export.put("quizAttempts", quizzes);

                        JSONArray exercises = new JSONArray();
                        for (ExerciseAttempt item : database.exerciseAttemptDao()
                                .getByLearner(learnerId)) {
                            JSONObject row = new JSONObject();
                            row.put("exerciseId", item.getExerciseId());
                            row.put("correct", item.isCorrect());
                            row.put("completedAt", item.getCompletedAt());
                            exercises.put(row);
                        }
                        export.put("exerciseAttempts", exercises);

                        JSONArray advancementAttempts = new JSONArray();
                        for (AdvancementTest test : database.advancementTestDao().getAll()) {
                            for (com.miashs.fluentlyenglish.data.entity.AdvancementTestAttempt item :
                                    database.advancementTestAttemptDao()
                                            .getForLearnerAndTest(learnerId, test.getId())) {
                                JSONObject row = new JSONObject();
                                row.put("sourceLevel", test.getSourceLevel());
                                row.put("targetLevel", test.getTargetLevel());
                                row.put("score", item.getScore());
                                row.put("passed", item.isPassed());
                                row.put("attemptedAt", item.getAttemptedAt());
                                advancementAttempts.put(row);
                            }
                        }
                        export.put("advancementTestAttempts", advancementAttempts);
                        String json = export.toString(2);
                        runOnUiThread(() -> {
                            if (!isFinishing() && !isDestroyed()) {
                                pendingExportJson = json;
                                exportDocumentLauncher.launch("fluently-learning-progress.json");
                            }
                        });
                    } catch (Exception exception) {
                        Log.e(TAG, "Could not prepare learner data export.", exception);
                        runOnUiThread(() -> {
                            if (!isFinishing() && !isDestroyed()) {
                                Toast.makeText(this, R.string.profile_export_error,
                                        Toast.LENGTH_LONG).show();
                            }
                        });
                    }
                });
            }

    private void writeExport(Uri uri) {
                String json = pendingExportJson;
                pendingExportJson = null;
                if (uri == null || json == null) {
                    return;
                }
                DatabaseExecutor.get().execute(() -> {
                    try (OutputStream output = getContentResolver().openOutputStream(uri);
                         OutputStreamWriter writer = output == null ? null
                                 : new OutputStreamWriter(output, StandardCharsets.UTF_8)) {
                        if (writer == null) {
                            throw new IllegalStateException("Could not open the selected export file.");
                        }
                        writer.write(json);
                        writer.flush();
                        runOnUiThread(() -> Toast.makeText(this, R.string.profile_export_saved,
                                Toast.LENGTH_SHORT).show());
                    } catch (Exception exception) {
                        Log.e(TAG, "Could not write learner data export.", exception);
                        runOnUiThread(() -> Toast.makeText(this, R.string.profile_export_error,
                                Toast.LENGTH_LONG).show());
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
