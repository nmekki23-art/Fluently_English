package com.miashs.fluentlyenglish;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.miashs.fluentlyenglish.auth.SessionManager;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;
import com.miashs.fluentlyenglish.data.entity.Exercise;
import com.miashs.fluentlyenglish.data.entity.ExerciseAttempt;
import com.miashs.fluentlyenglish.data.entity.Favorite;
import com.miashs.fluentlyenglish.data.entity.LessonProgress;
import com.miashs.fluentlyenglish.data.entity.Quiz;
import com.miashs.fluentlyenglish.data.entity.QuizAttempt;
import com.miashs.fluentlyenglish.data.entity.QuizQuestion;
import com.miashs.fluentlyenglish.data.entity.Vocabulary;
import com.miashs.fluentlyenglish.learning.ExerciseAnswerValidator;
import com.miashs.fluentlyenglish.learning.LearningProgressionService;
import com.miashs.fluentlyenglish.learning.QuizScoring;
import com.miashs.fluentlyenglish.learning.VocabularyMatcher;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PracticeActivity extends AppCompatActivity {

    public static final String EXTRA_MODE = "practice_mode";
    public static final String EXTRA_LESSON_ID = "practice_lesson_id";
    public static final String EXTRA_LESSON_TITLE = "practice_lesson_title";
    public static final String EXTRA_LEVEL = "practice_level";
    public static final String EXTRA_QUIZ_ID = "practice_quiz_id";
    public static final String MODE_EXERCISES = "exercises";
    public static final String MODE_QUIZ = "quiz";

    private static final String TAG = "PracticeActivity";
    private static final String STATE_INDEX = "question_index";
    private static final String STATE_SUBMITTED = "question_submitted";
    private static final String STATE_RESULTS = "showing_results";
    private static final String STATE_ANSWERS = "recorded_answers";
    private static final String STATE_CORRECT = "recorded_correct";
    private static final String STATE_DRAFT_ANSWER = "draft_answer";
    private static final String STATE_DRAFT_OPTION = "draft_option";

    private String mode;
    private String level;
    private String lessonTitle;
    private int lessonId;
    private int quizId;
    private int passingScore;
    private int questionIndex;
    private boolean submitted;
    private boolean showingResults;
    private String draftAnswer = "";
    private int draftOption = -1;

    private final ArrayList<String> recordedAnswers = new ArrayList<>();
    private final ArrayList<Boolean> recordedCorrect = new ArrayList<>();
    private List<Exercise> exercises = new ArrayList<>();
    private List<QuizQuestion> quizQuestions = new ArrayList<>();
    private List<Vocabulary> lessonVocabulary = new ArrayList<>();
    private final Set<Integer> favoriteVocabularyIds = new HashSet<>();

    private ProgressBar loading;
    private View content;
    private View error;
    private TextView header;
    private TextView progress;
    private TextView prompt;
    private RadioGroup options;
    private TextInputLayout answerLayout;
    private TextInputEditText answerInput;
    private TextView feedback;
    private TextView message;
    private LinearLayout practiceVocabularyActions;
    private Button submitButton;
    private Button nextButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        mode = getIntent().getStringExtra(EXTRA_MODE);
        lessonId = getIntent().getIntExtra(EXTRA_LESSON_ID, -1);
        lessonTitle = getIntent().getStringExtra(EXTRA_LESSON_TITLE);
        level = getIntent().getStringExtra(EXTRA_LEVEL);
        quizId = getIntent().getIntExtra(EXTRA_QUIZ_ID, -1);
        if (!MODE_EXERCISES.equals(mode) && !MODE_QUIZ.equals(mode)) {
            finish();
            return;
        }
        if (new SessionManager(this).getCurrentLearnerId() <= 0) {
            finish();
            return;
        }
        if (savedInstanceState != null) {
            questionIndex = savedInstanceState.getInt(STATE_INDEX, 0);
            submitted = savedInstanceState.getBoolean(STATE_SUBMITTED, false);
            showingResults = savedInstanceState.getBoolean(STATE_RESULTS, false);
            draftAnswer = savedInstanceState.getString(STATE_DRAFT_ANSWER, "");
            draftOption = savedInstanceState.getInt(STATE_DRAFT_OPTION, -1);
            ArrayList<String> answers = savedInstanceState.getStringArrayList(STATE_ANSWERS);
            if (answers != null) {
                recordedAnswers.addAll(answers);
            }
            boolean[] correct = savedInstanceState.getBooleanArray(STATE_CORRECT);
            if (correct != null) {
                for (boolean value : correct) {
                    recordedCorrect.add(value);
                }
            }
        }
        setContentView(R.layout.activity_practice);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.practiceRoot),
                (view, insets) -> {
                    Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    view.setPadding(systemBars.left, systemBars.top, systemBars.right,
                            systemBars.bottom);
                    return insets;
                });
        loading = findViewById(R.id.practiceLoading);
        content = findViewById(R.id.practiceContentScroll);
        error = findViewById(R.id.practiceError);
        header = findViewById(R.id.practiceHeader);
        progress = findViewById(R.id.practiceProgress);
        prompt = findViewById(R.id.practicePrompt);
        options = findViewById(R.id.practiceOptions);
        answerLayout = findViewById(R.id.practiceAnswerLayout);
        answerInput = findViewById(R.id.practiceAnswerInput);
        feedback = findViewById(R.id.practiceFeedback);
        practiceVocabularyActions = findViewById(R.id.practiceVocabularyActions);
        message = findViewById(R.id.practiceMessage);
        submitButton = findViewById(R.id.practiceSubmitButton);
        nextButton = findViewById(R.id.practiceNextButton);
        findViewById(R.id.practiceBackButton).setOnClickListener(view -> finish());
        submitButton.setOnClickListener(view -> submitAnswer());
        nextButton.setOnClickListener(view -> advance());
        loadQuestions();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt(STATE_INDEX, questionIndex);
        outState.putBoolean(STATE_SUBMITTED, submitted);
        outState.putBoolean(STATE_RESULTS, showingResults);
        outState.putString(STATE_DRAFT_ANSWER, answerInput == null || answerInput.getText() == null
                ? draftAnswer : answerInput.getText().toString());
        outState.putInt(STATE_DRAFT_OPTION,
                options == null ? draftOption : selectedOptionIndex());
        outState.putStringArrayList(STATE_ANSWERS, recordedAnswers);
        boolean[] correct = new boolean[recordedCorrect.size()];
        for (int index = 0; index < recordedCorrect.size(); index++) {
            correct[index] = recordedCorrect.get(index);
        }
        outState.putBooleanArray(STATE_CORRECT, correct);
        super.onSaveInstanceState(outState);
    }

    private void loadQuestions() {
        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                int currentLearnerId = new SessionManager(getApplicationContext())
                        .getCurrentLearnerId();
                com.miashs.fluentlyenglish.data.entity.Learner learner =
                        database.learnerDao().getById(currentLearnerId);
                if (learner == null) {
                    throw new IllegalStateException("Learner account no longer exists.");
                }
                if (MODE_EXERCISES.equals(mode)) {
                    exercises = database.exerciseDao().getByLesson(lessonId);
                    com.miashs.fluentlyenglish.data.entity.Lesson lesson =
                            database.lessonDao().getById(lessonId);
                    if (lesson == null || !lesson.isPublished()
                            || !learner.getLevel().equals(lesson.getLevel())) {
                        throw new IllegalStateException("This lesson is not available at your level.");
                    }
                } else {
                    Quiz quiz = database.quizDao().getById(quizId);
                    if (quiz == null) {
                        throw new IllegalStateException("Quiz was not found.");
                    }
                    passingScore = quiz.getPassingScore();
                    lessonId = quiz.getLessonId();
                    com.miashs.fluentlyenglish.data.entity.Lesson lesson =
                            database.lessonDao().getById(lessonId);
                    if (lesson == null || !lesson.isPublished()
                            || !learner.getLevel().equals(lesson.getLevel())
                            || !level.equals(learner.getLevel())) {
                        throw new IllegalStateException("This quiz is not available at your level.");
                    }
                    quizQuestions = database.quizQuestionDao().getByQuiz(quizId);
                }
                lessonVocabulary = database.vocabularyDao().getByLesson(lessonId);
                if (!lessonVocabulary.isEmpty()) {
                    List<Integer> vocabularyIds = new ArrayList<>();
                    for (Vocabulary vocabulary : lessonVocabulary) {
                        vocabularyIds.add(vocabulary.getVocabularyId());
                    }
                    favoriteVocabularyIds.addAll(database.favoriteDao()
                            .getVocabularyIdsByLearner(
                                    new SessionManager(getApplicationContext())
                                            .getCurrentLearnerId(),
                                    vocabularyIds
                            ));
                }
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    int questionCount = MODE_EXERCISES.equals(mode)
                            ? exercises.size() : quizQuestions.size();
                    if (questionCount == 0) {
                        loading.setVisibility(View.GONE);
                        ((TextView) error).setText(R.string.practice_empty);
                        error.setVisibility(View.VISIBLE);
                        return;
                    }
                    questionIndex = Math.min(questionIndex, questionCount - 1);
                    if (showingResults) {
                        renderResults();
                    } else {
                        renderQuestion();
                    }
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not load practice questions.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        loading.setVisibility(View.GONE);
                        error.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    private void renderQuestion() {
        loading.setVisibility(View.GONE);
        error.setVisibility(View.GONE);
        content.setVisibility(View.VISIBLE);
        header.setText(MODE_EXERCISES.equals(mode)
                ? getString(R.string.exercise_header, lessonTitle)
                : getString(R.string.quiz_header, level));
        int total = MODE_EXERCISES.equals(mode) ? exercises.size() : quizQuestions.size();
        progress.setText(getString(R.string.question_progress, questionIndex + 1, total));

        String questionPrompt;
        String exerciseType = null;
        String optionsJson;
        if (MODE_EXERCISES.equals(mode)) {
            Exercise exercise = exercises.get(questionIndex);
            questionPrompt = exercise.getPrompt();
            exerciseType = exercise.getExerciseType();
            optionsJson = exercise.getOptionsJson();
        } else {
            QuizQuestion question = quizQuestions.get(questionIndex);
            questionPrompt = question.getPrompt();
            optionsJson = question.getOptionsJson();
        }
        prompt.setText(questionPrompt);
        message.setVisibility(View.GONE);
        feedback.setVisibility(View.GONE);
        options.removeAllViews();
        options.setVisibility(View.VISIBLE);
        answerLayout.setVisibility(View.GONE);
        answerLayout.setError(null);
        answerInput.setText(draftAnswer);

        boolean fillBlank = MODE_EXERCISES.equals(mode)
                && ExerciseAnswerValidator.TYPE_FILL_BLANK.equals(exerciseType);
        if (fillBlank) {
            options.setVisibility(View.GONE);
            answerLayout.setVisibility(View.VISIBLE);
            answerInput.setEnabled(!submitted);
        } else {
            answerInput.setText(null);
            try {
                JSONArray optionArray = new JSONArray(optionsJson == null ? "[]" : optionsJson);
                for (int index = 0; index < optionArray.length(); index++) {
                    String option = optionArray.optString(index);
                    RadioButton radioButton = new RadioButton(this);
                    radioButton.setId(View.generateViewId());
                    radioButton.setText(option);
                    radioButton.setTextSize(15);
                    radioButton.setPadding(8, 12, 8, 12);
                    radioButton.setEnabled(!submitted);
                    options.addView(radioButton);
                    if (index == draftOption) {
                        options.check(radioButton.getId());
                    }
                }
            } catch (JSONException exception) {
                Log.e(TAG, "Question options are invalid.", exception);
                showPracticeError();
                return;
            }
        }
        renderPracticeVocabularyActions(false);

        submitButton.setVisibility(submitted ? View.GONE : View.VISIBLE);
        nextButton.setVisibility(submitted ? View.VISIBLE : View.GONE);
        nextButton.setText(questionIndex == total - 1
                ? MODE_EXERCISES.equals(mode) ? R.string.show_exercise_results
                : R.string.show_quiz_results
                : R.string.next_question);
        if (submitted && questionIndex < recordedAnswers.size()) {
            boolean correct = questionIndex < recordedCorrect.size()
                    && recordedCorrect.get(questionIndex);
            if (MODE_EXERCISES.equals(mode)) {
                showExerciseFeedback(exercises.get(questionIndex),
                        recordedAnswers.get(questionIndex), correct);
            } else {
                showQuizFeedback(correct);
            }
        }
    }

    private void submitAnswer() {
        if (submitted) {
            return;
        }
        String answer = readAnswer();
        if (ExerciseAnswerValidator.isEmpty(answer)) {
            message.setText(R.string.answer_required);
            message.setVisibility(View.VISIBLE);
            return;
        }
        message.setVisibility(View.GONE);
        boolean correct = MODE_EXERCISES.equals(mode)
                ? ExerciseAnswerValidator.isCorrect(
                exercises.get(questionIndex).getExerciseType(),
                answer,
                exercises.get(questionIndex).getCorrectAnswer())
                : selectedOptionIndex() == quizQuestions.get(questionIndex)
                .getCorrectAnswerIndex();
        if (MODE_EXERCISES.equals(mode)) {
            submitExerciseAnswer(answer, correct);
        } else {
            acceptAnswer(answer, correct);
            showQuizFeedback(correct);
        }
    }

    private void submitExerciseAnswer(String answer, boolean correct) {
        submitButton.setEnabled(false);
        Exercise exercise = exercises.get(questionIndex);
        int learnerId = new SessionManager(this).getCurrentLearnerId();
        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase.getDatabase(getApplicationContext()).exerciseAttemptDao().save(
                        new ExerciseAttempt(0, learnerId, exercise.getExerciseId(), correct,
                                System.currentTimeMillis()));
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    submitButton.setEnabled(true);
                    acceptAnswer(answer, correct);
                    showExerciseFeedback(exercise, answer, correct);
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not save exercise answer.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        submitButton.setEnabled(true);
                        message.setText(R.string.answer_save_error);
                        message.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    private void acceptAnswer(String answer, boolean correct) {
        while (recordedAnswers.size() <= questionIndex) {
            recordedAnswers.add("");
        }
        while (recordedCorrect.size() <= questionIndex) {
            recordedCorrect.add(false);
        }
        recordedAnswers.set(questionIndex, answer);
        recordedCorrect.set(questionIndex, correct);
        submitted = true;
        draftAnswer = answer;
        draftOption = selectedOptionIndex();
        if (MODE_EXERCISES.equals(mode)) {
            answerInput.setEnabled(false);
            for (int index = 0; index < options.getChildCount(); index++) {
                options.getChildAt(index).setEnabled(false);
            }
            submitButton.setVisibility(View.GONE);
            nextButton.setVisibility(View.VISIBLE);
            nextButton.setText(questionIndex == exercises.size() - 1
                    ? R.string.show_exercise_results : R.string.next_question);
        } else {
            submitButton.setVisibility(View.GONE);
            nextButton.setVisibility(View.VISIBLE);
            nextButton.setText(questionIndex == quizQuestions.size() - 1
                    ? R.string.show_quiz_results : R.string.next_question);
        }
    }

    private void showExerciseFeedback(Exercise exercise, String answer, boolean correct) {
        String result = getString(correct ? R.string.answer_correct : R.string.answer_incorrect);
        String correction = correct ? "" : getString(R.string.correct_answer_value,
                exercise.getCorrectAnswer());
        feedback.setText(getString(R.string.practice_feedback_format,
                result, correction, exercise.getExplanation()));
        feedback.setVisibility(View.VISIBLE);
        renderPracticeVocabularyActions(true);
    }

    private void showQuizFeedback(boolean correct) {
        QuizQuestion question = quizQuestions.get(questionIndex);
        String correctAnswer = getOption(question.getOptionsJson(),
                question.getCorrectAnswerIndex());
        String result = getString(correct ? R.string.answer_correct : R.string.answer_incorrect);
        feedback.setText(getString(R.string.practice_feedback_format,
                result, getString(R.string.correct_answer_value, correctAnswer),
                question.getExplanation()));
        feedback.setVisibility(View.VISIBLE);
        renderPracticeVocabularyActions(true);
    }

    private List<Vocabulary> vocabularyForCurrentQuestion(boolean includeExplanation) {
        List<String> displayedText = new ArrayList<>();
        if (MODE_EXERCISES.equals(mode)) {
            Exercise exercise = exercises.get(questionIndex);
            displayedText.add(exercise.getPrompt());
            displayedText.addAll(readOptions(exercise.getOptionsJson()));
            if (includeExplanation) {
                displayedText.add(exercise.getCorrectAnswer());
                displayedText.add(exercise.getExplanation());
            }
        } else {
            QuizQuestion question = quizQuestions.get(questionIndex);
            displayedText.add(question.getPrompt());
            displayedText.addAll(readOptions(question.getOptionsJson()));
            if (includeExplanation) {
                displayedText.add(getOption(question.getOptionsJson(),
                        question.getCorrectAnswerIndex()));
                displayedText.add(question.getExplanation());
            }
        }
        return VocabularyMatcher.findDisplayed(
                lessonVocabulary, displayedText.toArray(new String[0]));
    }

    private List<String> readOptions(String optionsJson) {
        List<String> parsedOptions = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(optionsJson == null ? "[]" : optionsJson);
            for (int index = 0; index < array.length(); index++) {
                parsedOptions.add(array.optString(index));
            }
        } catch (JSONException exception) {
            Log.e(TAG, "Could not read vocabulary from question options.", exception);
        }
        return parsedOptions;
    }

    private void renderPracticeVocabularyActions(boolean includeExplanation) {
        if (practiceVocabularyActions == null) {
            return;
        }
        practiceVocabularyActions.removeAllViews();
        for (Vocabulary vocabulary : vocabularyForCurrentQuestion(includeExplanation)) {
            practiceVocabularyActions.addView(createVocabularyButton(vocabulary));
        }
    }

    private MaterialButton createVocabularyButton(Vocabulary vocabulary) {
        MaterialButton button = new MaterialButton(this);
        updateVocabularyButton(button, vocabulary);
        button.setAllCaps(false);
        button.setTextSize(13);
        button.setTextColor(getColor(R.color.auth_blue));
        button.setStrokeColorResource(R.color.dashboard_border);
        button.setStrokeWidth(getResources().getDimensionPixelSize(R.dimen.favorite_button_stroke));
        button.setCornerRadius(getResources().getDimensionPixelSize(R.dimen.favorite_button_corner));
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                getColor(R.color.dashboard_surface)));
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setOnClickListener(view -> toggleVocabularyFavorite(vocabulary, button));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = getResources().getDimensionPixelSize(R.dimen.favorite_button_spacing);
        button.setLayoutParams(params);
        return button;
    }

    private void updateVocabularyButton(MaterialButton button, Vocabulary vocabulary) {
        boolean saved = favoriteVocabularyIds.contains(vocabulary.getVocabularyId());
        button.setText(getString(saved ? R.string.favorite_vocabulary_saved
                : R.string.favorite_save_vocabulary, vocabulary.getWord()));
        button.setContentDescription(button.getText());
    }

    private void toggleVocabularyFavorite(Vocabulary vocabulary, MaterialButton button) {
        int learnerId = new SessionManager(this).getCurrentLearnerId();
        if (learnerId <= 0) {
            Toast.makeText(this, R.string.favorite_add_error, Toast.LENGTH_SHORT).show();
            return;
        }
        boolean removing = favoriteVocabularyIds.contains(vocabulary.getVocabularyId());
        button.setEnabled(false);
        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                boolean wasSaved = database.favoriteDao().isFavorite(
                        learnerId, vocabulary.getVocabularyId());
                if (wasSaved) {
                    database.favoriteDao().remove(learnerId, vocabulary.getVocabularyId());
                } else {
                    database.favoriteDao().insert(new Favorite(
                            0, learnerId, vocabulary.getVocabularyId(),
                            System.currentTimeMillis()));
                }
                boolean isSaved = database.favoriteDao().isFavorite(
                        learnerId, vocabulary.getVocabularyId());
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (isSaved) {
                        favoriteVocabularyIds.add(vocabulary.getVocabularyId());
                    } else {
                        favoriteVocabularyIds.remove(vocabulary.getVocabularyId());
                    }
                    updateVocabularyButton(button, vocabulary);
                    button.setEnabled(true);
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not update vocabulary favorite.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        button.setEnabled(true);
                        Toast.makeText(this, removing
                                ? R.string.favorite_remove_error : R.string.favorite_add_error,
                                Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private String readAnswer() {
        if (MODE_EXERCISES.equals(mode)
                && ExerciseAnswerValidator.TYPE_FILL_BLANK.equals(
                exercises.get(questionIndex).getExerciseType())) {
            return answerInput.getText() == null ? "" : answerInput.getText().toString().trim();
        }
        int selected = selectedOptionIndex();
        if (selected < 0) {
            return "";
        }
        RadioButton radioButton = findViewById(options.getChildAt(selected).getId());
        return radioButton.getText().toString();
    }

    private int selectedOptionIndex() {
        int checkedId = options.getCheckedRadioButtonId();
        if (checkedId < 0) {
            return -1;
        }
        for (int index = 0; index < options.getChildCount(); index++) {
            if (options.getChildAt(index).getId() == checkedId) {
                return index;
            }
        }
        return -1;
    }

    private void advance() {
        if (!submitted) {
            return;
        }
        int total = MODE_EXERCISES.equals(mode) ? exercises.size() : quizQuestions.size();
        if (questionIndex < total - 1) {
            questionIndex++;
            submitted = false;
            draftAnswer = "";
            draftOption = -1;
            renderQuestion();
        } else if (MODE_EXERCISES.equals(mode)) {
            finishExercises();
        } else {
            finishQuiz();
        }
    }

    private void finishExercises() {
        nextButton.setEnabled(false);
        int correctCount = QuizScoring.countCorrect(recordedCorrect);
        int learnerId = new SessionManager(this).getCurrentLearnerId();
        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                database.runInTransaction(() -> {
                    LessonProgress previous = database.lessonProgressDao()
                            .getForLesson(learnerId, lessonId);
                    long now = System.currentTimeMillis();
                    database.lessonProgressDao().save(new LessonProgress(
                            previous == null ? 0 : previous.getProgressId(),
                            learnerId,
                            lessonId,
                            true,
                            now,
                            previous != null && previous.getCompletedAt() != null
                                    ? previous.getCompletedAt() : now
                    ));
                    com.miashs.fluentlyenglish.data.entity.Learner learner =
                            database.learnerDao().getById(learnerId);
                    if (learner != null) {
                        int score = QuizScoring.percentage(correctCount, exercises.size());
                        database.learnerPerformanceHistoryDao().insert(
                                new com.miashs.fluentlyenglish.data.entity
                                        .LearnerPerformanceHistory(0, learnerId,
                                        learner.getLevel(), "EXERCISE", lessonId,
                                        score, "OVERALL", now));
                        LearningProgressionService.refreshLevelProgress(
                                database, learnerId, learner.getLevel());
                    }
                });
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        nextButton.setEnabled(true);
                        showingResults = true;
                        renderResults();
                    }
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not save exercise completion.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        nextButton.setEnabled(true);
                        message.setText(R.string.progress_save_error);
                        message.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    private void finishQuiz() {
        nextButton.setEnabled(false);
        int correctCount = QuizScoring.countCorrect(recordedCorrect);
        int score = QuizScoring.percentage(correctCount, quizQuestions.size());
        int learnerId = new SessionManager(this).getCurrentLearnerId();
        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                database.runInTransaction(() -> {
                    long attemptId = database.quizAttemptDao().insert(new QuizAttempt(
                            0,
                            learnerId,
                            quizId,
                            score,
                            quizQuestions.size(),
                            correctCount,
                            System.currentTimeMillis()
                    ));
                    com.miashs.fluentlyenglish.data.entity.Learner learner =
                            database.learnerDao().getById(learnerId);
                    if (learner != null) {
                        database.learnerPerformanceHistoryDao().insert(
                                new com.miashs.fluentlyenglish.data.entity
                                        .LearnerPerformanceHistory(0, learnerId,
                                        learner.getLevel(), "QUIZ", (int) attemptId,
                                        score, "OVERALL", System.currentTimeMillis()));
                    }
                    if (score >= passingScore) {
                        LessonProgress previous = database.lessonProgressDao()
                                .getForLesson(learnerId, lessonId);
                        long now = System.currentTimeMillis();
                        database.lessonProgressDao().save(new LessonProgress(
                                previous == null ? 0 : previous.getProgressId(),
                                learnerId,
                                lessonId,
                                true,
                                now,
                                previous != null && previous.getCompletedAt() != null
                                        ? previous.getCompletedAt() : now
                        ));
                    }
                });
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        nextButton.setEnabled(true);
                        showingResults = true;
                        renderResults();
                    }
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not save quiz attempt.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        nextButton.setEnabled(true);
                        message.setText(R.string.progress_save_error);
                        message.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    private void renderResults() {
        setContentView(R.layout.activity_practice_results);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.practiceResultsRoot),
                (view, insets) -> {
                    Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    view.setPadding(systemBars.left, systemBars.top, systemBars.right,
                            systemBars.bottom);
                    return insets;
                });
        int total = MODE_EXERCISES.equals(mode) ? exercises.size() : quizQuestions.size();
        int correctCount = QuizScoring.countCorrect(recordedCorrect);
        int incorrectCount = total - correctCount;
        int percentage = QuizScoring.percentage(correctCount, total);
        TextView headline = findViewById(R.id.resultsHeadline);
        if (MODE_EXERCISES.equals(mode)) {
            headline.setText(R.string.exercises_complete);
        } else {
            headline.setText(percentage >= passingScore
                    ? R.string.quiz_passed : R.string.quiz_try_again);
        }
        ((TextView) findViewById(R.id.resultsPercentage))
                .setText(getString(R.string.score_percentage, percentage));
        ((TextView) findViewById(R.id.resultsCounts)).setText(getString(
                R.string.score_counts, correctCount, incorrectCount, total));

        LinearLayout reviewList = findViewById(R.id.resultsReviewList);
        for (int index = 0; index < total; index++) {
            View review = getLayoutInflater().inflate(
                    R.layout.item_answer_review, reviewList, false);
            String question;
            String correctAnswer;
            String explanation;
            List<String> visibleOptions = new ArrayList<>();
            if (MODE_EXERCISES.equals(mode)) {
                Exercise exercise = exercises.get(index);
                question = exercise.getPrompt();
                correctAnswer = exercise.getCorrectAnswer();
                explanation = exercise.getExplanation();
                visibleOptions.addAll(readOptions(exercise.getOptionsJson()));
            } else {
                QuizQuestion quizQuestion = quizQuestions.get(index);
                question = quizQuestion.getPrompt();
                explanation = quizQuestion.getExplanation();
                visibleOptions.addAll(readOptions(quizQuestion.getOptionsJson()));
                correctAnswer = getOption(quizQuestion.getOptionsJson(),
                        quizQuestion.getCorrectAnswerIndex());
            }
            ((TextView) review.findViewById(R.id.reviewQuestion)).setText(question);
            String userAnswer = index < recordedAnswers.size()
                    ? recordedAnswers.get(index) : getString(R.string.no_answer);
            ((TextView) review.findViewById(R.id.reviewYourAnswer))
                    .setText(getString(R.string.your_answer_value, userAnswer));
            ((TextView) review.findViewById(R.id.reviewCorrectAnswer))
                    .setText(getString(R.string.correct_answer_value, correctAnswer));
            List<String> reviewContent = new ArrayList<>(visibleOptions);
            reviewContent.add(question);
            reviewContent.add(correctAnswer);
            reviewContent.add(userAnswer);
            reviewContent.add(explanation);
            LinearLayout vocabularyActions = review.findViewById(R.id.reviewVocabularyActions);
            for (Vocabulary vocabulary : VocabularyMatcher.findDisplayed(
                    lessonVocabulary, reviewContent.toArray(new String[0]))) {
                vocabularyActions.addView(createVocabularyButton(vocabulary));
            }
            reviewList.addView(review);
        }
        ImageButton back = findViewById(R.id.resultsBackButton);
        back.setOnClickListener(view -> finish());
        findViewById(R.id.resultsBackToLessonsButton).setOnClickListener(view -> finish());
        findViewById(R.id.resultsRetryButton).setOnClickListener(view -> retry());
    }

    private void retry() {
        questionIndex = 0;
        submitted = false;
        showingResults = false;
        draftAnswer = "";
        draftOption = -1;
        recordedAnswers.clear();
        recordedCorrect.clear();
        setContentView(R.layout.activity_practice);
        bindPracticeViews();
        loadQuestions();
    }

    private void bindPracticeViews() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.practiceRoot),
                (view, insets) -> {
                    Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    view.setPadding(systemBars.left, systemBars.top, systemBars.right,
                            systemBars.bottom);
                    return insets;
                });
        loading = findViewById(R.id.practiceLoading);
        content = findViewById(R.id.practiceContentScroll);
        error = findViewById(R.id.practiceError);
        header = findViewById(R.id.practiceHeader);
        progress = findViewById(R.id.practiceProgress);
        prompt = findViewById(R.id.practicePrompt);
        options = findViewById(R.id.practiceOptions);
        answerLayout = findViewById(R.id.practiceAnswerLayout);
        answerInput = findViewById(R.id.practiceAnswerInput);
        feedback = findViewById(R.id.practiceFeedback);
        message = findViewById(R.id.practiceMessage);
        submitButton = findViewById(R.id.practiceSubmitButton);
        nextButton = findViewById(R.id.practiceNextButton);
        findViewById(R.id.practiceBackButton).setOnClickListener(view -> finish());
        submitButton.setOnClickListener(view -> submitAnswer());
        nextButton.setOnClickListener(view -> advance());
    }

    private String getOption(String optionsJson, int index) {
        try {
            JSONArray array = new JSONArray(optionsJson == null ? "[]" : optionsJson);
            return index >= 0 && index < array.length()
                    ? array.optString(index) : getString(R.string.answer_unavailable);
        } catch (JSONException exception) {
            Log.e(TAG, "Could not read answer options.", exception);
            return getString(R.string.answer_unavailable);
        }
    }

    private void showPracticeError() {
        content.setVisibility(View.GONE);
        error.setVisibility(View.VISIBLE);
    }
}
