package com.miashs.fluentlyenglish;

import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.miashs.fluentlyenglish.auth.SessionManager;
import com.miashs.fluentlyenglish.data.database.AdvancementTestSeeder;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;
import com.miashs.fluentlyenglish.data.entity.AdvancementTest;
import com.miashs.fluentlyenglish.data.entity.AdvancementTestQuestion;
import com.miashs.fluentlyenglish.data.entity.Learner;
import com.miashs.fluentlyenglish.data.entity.LearnerLevelProgress;
import com.miashs.fluentlyenglish.learning.LearningProgressionService;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

public class AdvancementTestActivity extends AppCompatActivity {

    private static final String TAG = "AdvancementTest";
    private static final String STATE_ANSWERS = "advancement_answers";

    private final List<RadioGroup> answerGroups = new ArrayList<>();
    private final List<TextInputEditText> fillAnswers = new ArrayList<>();
    private List<AdvancementTestQuestion> questions = new ArrayList<>();
    private int learnerId;
    private int testId;
    private String level;
    private boolean submitting;
    private ArrayList<String> restoredAnswers;
    private ProgressBar loading;
    private View content;
    private TextView error;
    private LinearLayout questionContainer;
    private MaterialButton submitButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_advancement_test);
        loading = findViewById(R.id.advancementLoading);
        content = findViewById(R.id.advancementContent);
        error = findViewById(R.id.advancementError);
        questionContainer = findViewById(R.id.advancementQuestions);
        submitButton = findViewById(R.id.advancementSubmitButton);
        findViewById(R.id.advancementBackButton).setOnClickListener(view -> finish());
        submitButton.setOnClickListener(view -> submit());
        learnerId = new SessionManager(this).getCurrentLearnerId();
        if (savedInstanceState != null) {
            restoredAnswers = savedInstanceState.getStringArrayList(STATE_ANSWERS);
        }
        if (learnerId <= 0) {
            finish();
            return;
        }
        loadTest();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        ArrayList<String> answers = new ArrayList<>();
        for (int index = 0; index < questions.size(); index++) {
            answers.add(index < answerGroups.size() ? readAnswer(index) : "");
        }
        outState.putStringArrayList(STATE_ANSWERS, answers);
        super.onSaveInstanceState(outState);
    }

    private void loadTest() {
        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                AdvancementTestSeeder.seedIfNeeded(database);
                Learner learner = database.learnerDao().getById(learnerId);
                if (learner == null) {
                    throw new IllegalStateException("Learner account no longer exists.");
                }
                level = learner.getLevel();
                AdvancementTest test = database.advancementTestDao().getForLevel(level);
                if (test == null || !test.isActive()) {
                    throw new IllegalStateException("No active test is configured for this level.");
                }
                LearnerLevelProgress progress = LearningProgressionService.refreshLevelProgress(
                        database, learnerId, level);
                if (!progress.isAdvancementTestUnlocked()) {
                    throw new IllegalStateException("Complete every required lesson first.");
                }
                questions = database.advancementTestQuestionDao().getForTest(test.getId());
                if (questions.isEmpty()) {
                    throw new IllegalStateException("The advancement test has no questions.");
                }
                testId = test.getId();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    ((TextView) findViewById(R.id.advancementTitle)).setText(
                            getString(R.string.advancement_title, level));
                    renderQuestions();
                    loading.setVisibility(View.GONE);
                    content.setVisibility(View.VISIBLE);
                    submitButton.setVisibility(View.VISIBLE);
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not load advancement test.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        loading.setVisibility(View.GONE);
                        error.setText(exception.getMessage() == null
                                ? getString(R.string.advancement_load_error)
                                : exception.getMessage());
                        error.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    private void renderQuestions() {
        questionContainer.removeAllViews();
        answerGroups.clear();
        fillAnswers.clear();
        for (int index = 0; index < questions.size(); index++) {
            AdvancementTestQuestion question = questions.get(index);
            TextView prompt = new TextView(this);
            prompt.setText(getString(R.string.advancement_question, index + 1,
                    question.getPrompt()));
            prompt.setTextColor(getColor(R.color.auth_text));
            prompt.setTextSize(17);
            prompt.setPadding(0, dp(index == 0 ? 8 : 20), 0, dp(8));
            questionContainer.addView(prompt);
            if (AdvancementTestQuestion.TYPE_FILL_BLANK.equals(question.getQuestionType())) {
                TextInputLayout inputLayout = new TextInputLayout(this);
                inputLayout.setHint(R.string.advancement_fill_hint);
                TextInputEditText input = new TextInputEditText(this);
                input.setSingleLine(true);
                input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
                inputLayout.addView(input);
                questionContainer.addView(inputLayout);
                fillAnswers.add(input);
                answerGroups.add(null);
                continue;
            }
            JSONArray options;
            try {
                options = new JSONArray(question.getOptionsJson());
            } catch (JSONException exception) {
                throw new IllegalStateException("An advancement question has invalid options.",
                        exception);
            }
            RadioGroup group = new RadioGroup(this);
            group.setOrientation(RadioGroup.VERTICAL);
            for (int optionIndex = 0; optionIndex < options.length(); optionIndex++) {
                RadioButton button = new RadioButton(this);
                button.setId(View.generateViewId());
                button.setText(options.optString(optionIndex));
                button.setTextColor(getColor(R.color.auth_text));
                button.setTag(options.optString(optionIndex));
                group.addView(button);
            }
            questionContainer.addView(group);
            answerGroups.add(group);
            fillAnswers.add(null);
        }
        if (restoredAnswers != null) {
            for (int index = 0; index < Math.min(restoredAnswers.size(), questions.size()); index++) {
                String answer = restoredAnswers.get(index);
                if (answerGroups.get(index) != null) {
                    RadioGroup group = answerGroups.get(index);
                    for (int child = 0; child < group.getChildCount(); child++) {
                        RadioButton button = (RadioButton) group.getChildAt(child);
                        if (answer.equals(button.getTag())) {
                            button.setChecked(true);
                        }
                    }
                } else if (fillAnswers.get(index) != null) {
                    fillAnswers.get(index).setText(answer);
                }
            }
        }
    }

    private String readAnswer(int index) {
        RadioGroup group = answerGroups.get(index);
        if (group == null) {
            TextInputEditText input = fillAnswers.get(index);
            return input == null || input.getText() == null ? ""
                    : input.getText().toString().trim();
        }
        int checkedId = group.getCheckedRadioButtonId();
        if (checkedId < 0) {
            return "";
        }
        RadioButton checked = group.findViewById(checkedId);
        return checked == null || checked.getTag() == null ? "" : checked.getTag().toString();
    }

    private void submit() {
        if (submitting) {
            return;
        }
        ArrayList<String> answers = new ArrayList<>();
        for (int index = 0; index < questions.size(); index++) {
            String answer = readAnswer(index);
            if (answer.isEmpty()) {
                Toast.makeText(this, R.string.advancement_answer_all, Toast.LENGTH_SHORT).show();
                return;
            }
            answers.add(answer);
        }
        try {
            LearningProgressionService.score(questions, answers);
        } catch (IllegalArgumentException exception) {
            Toast.makeText(this, R.string.advancement_answer_all, Toast.LENGTH_SHORT).show();
            return;
        }
        submitting = true;
        submitButton.setEnabled(false);
        DatabaseExecutor.get().execute(() -> {
            try {
                LearningProgressionService.AttemptResult result =
                        LearningProgressionService.recordAdvancementAttempt(
                                AppDatabase.getDatabase(getApplicationContext()),
                                learnerId, testId, questions, answers);
                runOnUiThread(() -> showResult(result));
            } catch (Exception exception) {
                Log.e(TAG, "Could not save advancement test attempt.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        submitting = false;
                        submitButton.setEnabled(true);
                        Toast.makeText(this, exception.getMessage() == null
                                        ? R.string.advancement_save_error
                                        : R.string.advancement_save_error,
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void showResult(LearningProgressionService.AttemptResult result) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        String message;
        if (!result.isPassed()) {
            message = getString(R.string.advancement_failed, result.getScore());
        } else if (result.isFinalLevelCompleted()) {
            message = getString(R.string.advancement_completed, result.getScore());
        } else {
            message = getString(R.string.advancement_promoted, result.getScore(),
                    result.getNextLevel());
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.advancement_result_title)
                .setMessage(message)
                .setPositiveButton(R.string.dialog_ok, (dialog, which) -> finish())
                .setCancelable(false)
                .show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
