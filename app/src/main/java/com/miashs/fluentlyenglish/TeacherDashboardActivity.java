package com.miashs.fluentlyenglish;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.miashs.fluentlyenglish.auth.SessionManager;
import com.miashs.fluentlyenglish.auth.TeacherAuthorization;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;
import com.miashs.fluentlyenglish.data.entity.DeletedSeedLesson;
import com.miashs.fluentlyenglish.data.entity.Learner;
import com.miashs.fluentlyenglish.data.entity.Lesson;
import com.miashs.fluentlyenglish.data.entity.LessonProgress;
import com.miashs.fluentlyenglish.data.entity.QuizAttempt;
import com.miashs.fluentlyenglish.data.entity.Vocabulary;
import com.miashs.fluentlyenglish.learning.LessonEditorCodec;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class TeacherDashboardActivity extends AppCompatActivity {

    private static final String TAG = "TeacherDashboard";
    private static final String[] LEVELS = {"A1", "A2", "B1", "B2"};

    private SessionManager sessions;
    private ProgressBar loading;
    private TextView error;
    private ViewGroup content;
    private LinearLayout lessonList;
    private LinearLayout learnerList;
    private TextView emptyLessons;
    private TextView emptyLearners;
    private boolean firstResume = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_teacher_dashboard);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.teacherDashboardRoot),
                (view, insets) -> {
                    Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    view.setPadding(systemBars.left, systemBars.top, systemBars.right,
                            systemBars.bottom);
                    return insets;
                });

        sessions = new SessionManager(this);
        loading = findViewById(R.id.teacherLoading);
        error = findViewById(R.id.teacherError);
        content = findViewById(R.id.teacherContent);
        lessonList = findViewById(R.id.teacherLessonsList);
        learnerList = findViewById(R.id.teacherLearnersList);
        emptyLessons = findViewById(R.id.teacherLessonsEmpty);
        emptyLearners = findViewById(R.id.teacherLearnersEmpty);
        findViewById(R.id.teacherSettingsButton).setOnClickListener(view ->
                startActivity(new Intent(this, SettingsActivity.class)));
        findViewById(R.id.teacherAddLesson).setOnClickListener(view -> openLessonEditor(null));
        loadDashboard();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (firstResume) {
            firstResume = false;
        } else if (sessions != null && content != null) {
            loadDashboard();
        }
    }

    private void loadDashboard() {
        int teacherId = sessions.getCurrentLearnerId();
        loading.setVisibility(View.VISIBLE);
        error.setVisibility(View.GONE);
        content.setVisibility(View.GONE);
        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                Learner teacher = database.learnerDao().getById(teacherId);
                TeacherAuthorization.requireTeacherOrManager(teacher);
                List<Learner> learners = database.learnerDao()
                        .getByRole(Learner.ROLE_LEARNER);
                List<Lesson> lessons = database.lessonDao().getAllForTeacher();
                List<LearnerOverview> overviews = new ArrayList<>();
                for (Learner learner : learners) {
                    List<LessonProgress> progress = database.lessonProgressDao()
                            .getByLearner(learner.getLearnerId());
                    int completedLessons = 0;
                    for (LessonProgress record : progress) {
                        if (record.isCompleted()) {
                            completedLessons++;
                        }
                    }
                    List<QuizAttempt> attempts = database.quizAttemptDao()
                            .getByLearner(learner.getLearnerId());
                    int exerciseAttempts = database.exerciseAttemptDao()
                            .getByLearner(learner.getLearnerId()).size();
                    overviews.add(new LearnerOverview(
                            learner, completedLessons, exerciseAttempts, attempts));
                }
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    loading.setVisibility(View.GONE);
                    content.setVisibility(View.VISIBLE);
                    TextView welcome = findViewById(R.id.teacherWelcome);
                    welcome.setText(getString(R.string.teacher_dashboard_welcome,
                            teacher.getName() == null ? "" : teacher.getName()));
                    ((TextView) findViewById(R.id.teacherLearnerCount)).setText(
                            getString(R.string.teacher_total_learners, learners.size()));
                    ((TextView) findViewById(R.id.teacherLessonCount)).setText(
                            getString(R.string.teacher_total_lessons, lessons.size()));
                    renderLessons(lessons);
                    renderLearners(overviews);
                });
            } catch (SecurityException exception) {
                Log.w(TAG, "Blocked unauthorized access to teacher dashboard.");
                runOnUiThread(() -> routeUnauthorized(teacherId));
            } catch (Exception exception) {
                Log.e(TAG, "Could not load teacher dashboard.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        loading.setVisibility(View.GONE);
                        error.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    private void renderLessons(List<Lesson> lessons) {
        lessonList.removeAllViews();
        emptyLessons.setVisibility(lessons.isEmpty() ? View.VISIBLE : View.GONE);
        for (Lesson lesson : lessons) {
            View item = LayoutInflater.from(this)
                    .inflate(R.layout.item_teacher_lesson, lessonList, false);
            ((TextView) item.findViewById(R.id.teacherLessonTitle))
                    .setText(lesson.getTitle());
            ((TextView) item.findViewById(R.id.teacherLessonStatus))
                    .setText(getString(lesson.isPublished()
                            ? R.string.teacher_lesson_published
                            : R.string.teacher_lesson_unpublished) + " · " + lesson.getLevel());
            item.findViewById(R.id.teacherEditLesson).setOnClickListener(
                    view -> openLessonEditor(lesson));
            item.findViewById(R.id.teacherDeleteLesson).setOnClickListener(
                    view -> confirmDelete(lesson));
            lessonList.addView(item);
        }
    }

    private void renderLearners(List<LearnerOverview> learners) {
        learnerList.removeAllViews();
        emptyLearners.setVisibility(learners.isEmpty() ? View.VISIBLE : View.GONE);
        for (LearnerOverview overview : learners) {
            View item = LayoutInflater.from(this)
                    .inflate(R.layout.item_teacher_learner, learnerList, false);
            ((TextView) item.findViewById(R.id.teacherLearnerName))
                    .setText(overview.learner.getName());
            ((TextView) item.findViewById(R.id.teacherLearnerEmail))
                    .setText(overview.learner.getEmail());
            ((TextView) item.findViewById(R.id.teacherLearnerSummary))
                    .setText(getLearnerSummary(overview));
            item.setOnClickListener(view -> showLearnerDetails(overview));
            learnerList.addView(item);
        }
    }

    private String getLearnerSummary(LearnerOverview overview) {
        int average = overview.getAverageScore();
        String averageText = overview.attempts.isEmpty()
                ? getString(R.string.teacher_no_quiz_scores)
                : getString(R.string.teacher_quiz_average, average);
        return getString(R.string.teacher_learner_summary,
                overview.completedLessons, overview.attempts.size(), averageText);
    }

    private void showLearnerDetails(LearnerOverview overview) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.teacher_learner_progress_title)
                .setMessage(getString(R.string.teacher_learner_detail,
                                overview.learner.getName(),
                                overview.learner.getEmail(),
                                learnerLevelLabel(overview.learner),
                                overview.completedLessons,
                                overview.attempts.size(),
                                overview.attempts.isEmpty()
                                        ? getString(R.string.teacher_no_quiz_scores)
                                        : getString(R.string.teacher_quiz_average,
                                        overview.getAverageScore()))
                        + "\n" + getString(R.string.teacher_exercise_count,
                        overview.exerciseAttempts)
                        + "\n" + getString(R.string.teacher_quiz_scores,
                        overview.getQuizScoreSummary(this)))
                .setPositiveButton(R.string.dialog_ok, null)
                .show();
    }

    private String learnerLevelLabel(Learner learner) {
        return Learner.LEVEL_UNASSESSED.equals(learner.getLevel())
                ? getString(R.string.profile_level_unassessed) : learner.getLevel();
    }

    private void openLessonEditor(Lesson selectedLesson) {
        int teacherId = sessions.getCurrentLearnerId();
        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                TeacherAuthorization.requireTeacherOrManager(
                        database.learnerDao().getById(teacherId));
                Lesson lesson = selectedLesson == null ? null
                        : database.lessonDao().getById(selectedLesson.getLessonId());
                List<Vocabulary> vocabulary = lesson == null ? new ArrayList<>()
                        : database.vocabularyDao().getByLesson(lesson.getLessonId());
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        showLessonEditor(lesson, vocabulary);
                    }
                });
            } catch (SecurityException exception) {
                Log.w(TAG, "Blocked unauthorized lesson editing.");
                runOnUiThread(() -> routeUnauthorized(teacherId));
            } catch (Exception exception) {
                Log.e(TAG, "Could not load lesson for editing.", exception);
                runOnUiThread(() -> showError(R.string.teacher_save_error));
            }
        });
    }

    private void showLessonEditor(Lesson lesson, List<Vocabulary> vocabulary) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int horizontalPadding = getResources().getDimensionPixelSize(
                R.dimen.teacher_editor_horizontal_padding);
        form.setPadding(horizontalPadding, 8, horizontalPadding, 8);

        TextInputEditText title = addTextField(form, R.string.teacher_lesson_title_hint,
                lesson == null ? "" : lesson.getTitle(), false);
        title.setId(R.id.teacherEditorTitle);
        TextInputEditText description = addTextField(form,
                R.string.teacher_lesson_description_hint,
                lesson == null ? "" : lesson.getDescription(), true);
        description.setId(R.id.teacherEditorDescription);
        MaterialAutoCompleteTextView level = new MaterialAutoCompleteTextView(this);
        level.setId(R.id.teacherEditorLevel);
        level.setHint(R.string.teacher_lesson_level_hint);
        level.setInputType(InputType.TYPE_NULL);
        level.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, LEVELS));
        level.setText(lesson == null ? LEVELS[0] : lesson.getLevel(), false);
        form.addView(level, editorLayoutParams());

        String explanationText = "";
        if (lesson != null && lesson.getContent() != null) {
            try {
                explanationText = new org.json.JSONObject(lesson.getContent())
                        .optString("explanation", lesson.getContent());
            } catch (org.json.JSONException exception) {
                explanationText = lesson.getContent();
            }
        }
        TextInputEditText explanation = addTextField(form,
                R.string.teacher_lesson_explanation_hint, explanationText, true);
        explanation.setId(R.id.teacherEditorExplanation);
        TextInputEditText examples = addTextField(form,
                R.string.teacher_lesson_examples_hint,
                lesson == null ? "" : LessonEditorCodec.formatExamples(lesson.getContent()),
                true);
        examples.setId(R.id.teacherEditorExamples);
        TextInputEditText words = addTextField(form,
                R.string.teacher_lesson_vocabulary_hint,
                LessonEditorCodec.formatVocabulary(vocabulary), true);
        words.setId(R.id.teacherEditorVocabulary);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.addView(form);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(lesson == null ? R.string.teacher_add_lesson : R.string.teacher_edit)
                .setView(scroll)
                .setNegativeButton(R.string.dialog_cancel, null)
                .setPositiveButton(R.string.dialog_ok, null)
                .create();
        dialog.setOnShowListener(ignored ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view ->
                        saveLesson(lesson, level, title, description, explanation,
                                examples, words, dialog)));
        dialog.show();
    }

    private TextInputEditText addTextField(ViewGroup parent, int hintResource,
                                           String initialValue, boolean multiline) {
        TextInputLayout inputLayout = new TextInputLayout(this);
        inputLayout.setHint(getString(hintResource));
        TextInputEditText input = new TextInputEditText(inputLayout.getContext());
        input.setText(initialValue);
        input.setSingleLine(!multiline);
        if (multiline) {
            input.setMinLines(2);
            input.setMaxLines(5);
            input.setGravity(Gravity.TOP | Gravity.START);
        }
        inputLayout.addView(input);
        parent.addView(inputLayout, editorLayoutParams());
        return input;
    }

    private LinearLayout.LayoutParams editorLayoutParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = getResources().getDimensionPixelSize(
                R.dimen.teacher_editor_field_spacing);
        return params;
    }

    private void saveLesson(Lesson original, MaterialAutoCompleteTextView level,
                            EditText title, EditText description, EditText explanation,
                            EditText examples, EditText vocabulary, Dialog dialog) {
        String levelValue = level.getText() == null ? "" : level.getText().toString().trim();
        String titleValue = text(title);
        String descriptionValue = text(description);
        String explanationValue = text(explanation);
        if (!isValidLevel(levelValue) || titleValue.isEmpty() || descriptionValue.isEmpty()
                || explanationValue.isEmpty()) {
            showError(R.string.teacher_editor_required);
            return;
        }

        final String content;
        final List<LessonEditorCodec.VocabularyEntry> words;
        try {
            content = LessonEditorCodec.createContent(explanationValue, text(examples));
            words = LessonEditorCodec.parseVocabulary(text(vocabulary));
        } catch (IllegalArgumentException exception) {
            String message = exception.getMessage() != null
                    && exception.getMessage().contains("unique")
                    ? getString(R.string.teacher_duplicate_vocabulary)
                    : exception.getMessage() != null && exception.getMessage().contains("example")
                    ? getString(R.string.teacher_examples_invalid)
                    : getString(R.string.teacher_vocabulary_invalid);
            showError(message);
            return;
        }

        int teacherId = sessions.getCurrentLearnerId();
        long now = System.currentTimeMillis();
        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                database.runInTransaction(() -> {
                    TeacherAuthorization.requireTeacherOrManager(
                            database.learnerDao().getById(teacherId));
                    Lesson current = original == null ? null
                            : database.lessonDao().getById(original.getLessonId());
                    if (original != null && current == null) {
                        throw new IllegalStateException("The selected lesson no longer exists.");
                    }
                    Integer ownerId = current == null ? teacherId : current.getCreatedByLearnerId();
                    String languageCode = current == null ? "en" : current.getLanguageCode();
                    int lessonId;
                    Lesson updated = new Lesson(
                            current == null ? 0 : current.getLessonId(),
                            ownerId,
                            levelValue,
                            languageCode == null ? "en" : languageCode,
                            titleValue,
                            descriptionValue,
                            content,
                            true,
                            current == null ? now : current.getCreatedAt(),
                            now
                    );
                    if (current == null) {
                        lessonId = (int) database.lessonDao().insert(updated);
                        if (lessonId <= 0) {
                            throw new IllegalStateException("Could not create the lesson.");
                        }
                    } else {
                        if (current.getCreatedByLearnerId() == null
                                && (!current.getLevel().equals(levelValue)
                                || !current.getTitle().equals(titleValue))) {
                            database.deletedSeedLessonDao().insert(new DeletedSeedLesson(
                                    current.getLevel(), current.getLanguageCode(),
                                    current.getTitle(), now));
                        }
                        if (database.lessonDao().update(updated) != 1) {
                            throw new IllegalStateException("Could not update the lesson.");
                        }
                        lessonId = current.getLessonId();
                    }
                    saveVocabulary(database, lessonId, words);
                });
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    dialog.dismiss();
                    Toast.makeText(this, R.string.teacher_save_success, Toast.LENGTH_SHORT).show();
                    loadDashboard();
                });
            } catch (SecurityException exception) {
                Log.w(TAG, "Blocked unauthorized lesson save.");
                runOnUiThread(() -> routeUnauthorized(teacherId));
            } catch (Exception exception) {
                Log.e(TAG, "Could not save teacher lesson.", exception);
                runOnUiThread(() -> showError(R.string.teacher_save_error));
            }
        });
    }

    private static void saveVocabulary(AppDatabase database, int lessonId,
                                       List<LessonEditorCodec.VocabularyEntry> entries) {
        Map<String, Vocabulary> existingByWord = new HashMap<>();
        for (Vocabulary existing : database.vocabularyDao().getByLesson(lessonId)) {
            existingByWord.put(existing.getWord().toLowerCase(Locale.ROOT), existing);
        }
        Set<Integer> retainedIds = new HashSet<>();
        for (LessonEditorCodec.VocabularyEntry entry : entries) {
            Vocabulary existing = existingByWord.get(entry.getWord().toLowerCase(Locale.ROOT));
            Vocabulary value = new Vocabulary(
                    existing == null ? 0 : existing.getVocabularyId(),
                    lessonId,
                    entry.getWord(),
                    entry.getTranslation(),
                    "en",
                    entry.getPronunciation(),
                    entry.getExample()
            );
            if (existing == null) {
                database.vocabularyDao().insert(value);
            } else {
                database.vocabularyDao().update(value);
                retainedIds.add(existing.getVocabularyId());
            }
        }
        for (Vocabulary existing : existingByWord.values()) {
            if (!retainedIds.contains(existing.getVocabularyId())) {
                database.vocabularyDao().delete(existing);
            }
        }
    }

    private void confirmDelete(Lesson selectedLesson) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.teacher_delete_title)
                .setMessage(getString(R.string.teacher_delete_message,
                        selectedLesson.getTitle()))
                .setNegativeButton(R.string.dialog_cancel, null)
                .setPositiveButton(R.string.teacher_delete, (dialog, which) ->
                        deleteLesson(selectedLesson.getLessonId()))
                .show();
    }

    private void deleteLesson(int lessonId) {
        int teacherId = sessions.getCurrentLearnerId();
        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                database.runInTransaction(() -> {
                    TeacherAuthorization.requireTeacherOrManager(
                            database.learnerDao().getById(teacherId));
                    Lesson lesson = database.lessonDao().getById(lessonId);
                    if (lesson == null) {
                        return;
                    }
                    if (lesson.getCreatedByLearnerId() == null) {
                        database.deletedSeedLessonDao().insert(new DeletedSeedLesson(
                                lesson.getLevel(), lesson.getLanguageCode(), lesson.getTitle(),
                                System.currentTimeMillis()));
                    }
                    database.lessonDao().delete(lesson);
                });
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(this, R.string.teacher_delete_success,
                                Toast.LENGTH_SHORT).show();
                        loadDashboard();
                    }
                });
            } catch (SecurityException exception) {
                Log.w(TAG, "Blocked unauthorized lesson deletion.");
                runOnUiThread(() -> routeUnauthorized(teacherId));
            } catch (Exception exception) {
                Log.e(TAG, "Could not delete teacher lesson.", exception);
                runOnUiThread(() -> showError(R.string.teacher_save_error));
            }
        });
    }

    private void routeUnauthorized(int learnerId) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (learnerId <= 0) {
            sessions.clearSession();
            Intent login = new Intent(this, LoginActivity.class);
            login.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(login);
        } else {
            Toast.makeText(this, R.string.teacher_unauthorized, Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, MainActivity.class));
        }
        finish();
    }

    private void showError(int messageResource) {
        Toast.makeText(this, messageResource, Toast.LENGTH_LONG).show();
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private static boolean isValidLevel(String level) {
        for (String validLevel : LEVELS) {
            if (validLevel.equals(level)) {
                return true;
            }
        }
        return false;
    }

    private static String text(EditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    private static final class LearnerOverview {
        private final Learner learner;
        private final int completedLessons;
        private final int exerciseAttempts;
        private final List<QuizAttempt> attempts;

        private LearnerOverview(Learner learner, int completedLessons, int exerciseAttempts,
                                List<QuizAttempt> attempts) {
            this.learner = learner;
            this.completedLessons = completedLessons;
            this.exerciseAttempts = exerciseAttempts;
            this.attempts = attempts;
        }

        private int getAverageScore() {
            if (attempts.isEmpty()) {
                return 0;
            }
            long total = 0;
            for (QuizAttempt attempt : attempts) {
                total += attempt.getScore();
            }
            return (int) (total / attempts.size());
        }

        private String getQuizScoreSummary(TeacherDashboardActivity activity) {
            if (attempts.isEmpty()) {
                return activity.getString(R.string.teacher_no_quiz_scores);
            }
            StringBuilder scores = new StringBuilder();
            int limit = Math.min(5, attempts.size());
            for (int index = 0; index < limit; index++) {
                if (scores.length() > 0) {
                    scores.append(", ");
                }
                scores.append(activity.getString(R.string.teacher_quiz_average,
                        attempts.get(index).getScore()));
            }
            return scores.toString();
        }
    }
}
