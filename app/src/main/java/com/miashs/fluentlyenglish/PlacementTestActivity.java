package com.miashs.fluentlyenglish;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.radiobutton.MaterialRadioButton;
import com.miashs.fluentlyenglish.auth.SessionManager;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;
import com.miashs.fluentlyenglish.data.entity.Learner;
import com.miashs.fluentlyenglish.data.entity.PlacementTestProgress;
import com.miashs.fluentlyenglish.data.entity.PlacementTestResult;
import com.miashs.fluentlyenglish.learning.LearningProgressionService;
import com.miashs.fluentlyenglish.learning.PlacementQuestion;
import com.miashs.fluentlyenglish.learning.PlacementQuestionBank;
import com.miashs.fluentlyenglish.learning.PlacementScoring;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class PlacementTestActivity extends AppCompatActivity {

    public static final String EXTRA_RETAKE = "placement_retake";
    public static final String EXTRA_REASSESSMENT = "placement_reassessment";
    private static final String STATE_INDEX = "placement_question_index";
    private static final String STATE_ANSWERS = "placement_answers";
    private static final String TAG = "PlacementTestActivity";

    private final List<PlacementQuestion> questions = PlacementQuestionBank.getQuestions();
    private final int[] answers = new int[60];
    private int currentQuestion;
    private boolean submitting;
    private boolean saveErrorShown;
    private int learnerId;
    private RadioGroup answerGroup;
    private MaterialRadioButton[] answerButtons;
    private MaterialButton previousButton;
    private MaterialButton nextButton;
    private LinearProgressIndicator progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_placement_test);
        Arrays.fill(answers, -1);
        learnerId = new SessionManager(this).getCurrentLearnerId();
        if (learnerId <= 0) {
            finish();
            return;
        }

        answerGroup = findViewById(R.id.placementAnswerGroup);
        answerButtons = new MaterialRadioButton[]{
                findViewById(R.id.placementAnswer0), findViewById(R.id.placementAnswer1),
                findViewById(R.id.placementAnswer2), findViewById(R.id.placementAnswer3)
        };
        previousButton = findViewById(R.id.placementPreviousButton);
        nextButton = findViewById(R.id.placementNextButton);
        progressBar = findViewById(R.id.placementProgressBar);
        answerGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId < 0 || currentQuestion >= answers.length || submitting) {
                return;
            }
            for (int index = 0; index < answerButtons.length; index++) {
                if (answerButtons[index].getId() == checkedId) {
                    answers[currentQuestion] = index;
                    saveProgress();
                    break;
                }
            }
        });
        previousButton.setOnClickListener(view -> moveTo(currentQuestion - 1));
        nextButton.setOnClickListener(view -> {
            if (answers[currentQuestion] < 0) {
                Toast.makeText(this, R.string.placement_answer_required, Toast.LENGTH_SHORT).show();
                return;
            }
            if (currentQuestion == questions.size() - 1) {
                submitTest();
            } else {
                moveTo(currentQuestion + 1);
            }
        });

        boolean retake = getIntent().getBooleanExtra(EXTRA_RETAKE, false);
        if (savedInstanceState != null) {
            currentQuestion = savedInstanceState.getInt(STATE_INDEX, 0);
            int[] savedAnswers = savedInstanceState.getIntArray(STATE_ANSWERS);
            if (savedAnswers != null && savedAnswers.length == answers.length) {
                System.arraycopy(savedAnswers, 0, answers, 0, answers.length);
            }
            renderQuestion();
        } else if (retake) {
            DatabaseExecutor.get().execute(() -> {
                try {
                    AppDatabase.getDatabase(getApplicationContext())
                            .placementTestProgressDao().deleteByLearner(learnerId);
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            renderQuestion();
                        }
                    });
                } catch (Exception exception) {
                    Log.e(TAG, "Could not clear previous placement progress for a retake.",
                            exception);
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            Toast.makeText(this, R.string.placement_save_error,
                                    Toast.LENGTH_LONG).show();
                            finish();
                        }
                    });
                }
            });
        } else {
            restoreProgress();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt(STATE_INDEX, currentQuestion);
        outState.putIntArray(STATE_ANSWERS, answers);
        super.onSaveInstanceState(outState);
    }

    private void restoreProgress() {
        DatabaseExecutor.get().execute(() -> {
            try {
                PlacementTestProgress progress = AppDatabase.getDatabase(getApplicationContext())
                        .placementTestProgressDao().getByLearner(learnerId);
                if (progress != null) {
                    JSONArray savedAnswers = new JSONArray(progress.getAnswersJson());
                    if (savedAnswers.length() == answers.length) {
                        for (int index = 0; index < answers.length; index++) {
                            answers[index] = savedAnswers.optInt(index, -1);
                        }
                        currentQuestion = Math.max(0,
                                Math.min(progress.getCurrentQuestion(), questions.size() - 1));
                    }
                }
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        renderQuestion();
                    }
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not restore placement test progress.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(this, R.string.placement_save_error, Toast.LENGTH_LONG).show();
                        renderQuestion();
                    }
                });
            }
        });
    }

    private void renderQuestion() {
        PlacementQuestion question = questions.get(currentQuestion);
        ((android.widget.TextView) findViewById(R.id.placementTestProgressText))
                .setText(getString(R.string.placement_question_progress,
                        currentQuestion + 1, questions.size()));
        progressBar.setProgressCompat(currentQuestion + 1, true);
        ((android.widget.TextView) findViewById(R.id.placementQuestionLevel))
                .setText(getString(R.string.placement_level_label, question.getLevel()));
        ((android.widget.TextView) findViewById(R.id.placementQuestionSkill))
                .setText(skillLabel(question.getSkill()));
        ((android.widget.TextView) findViewById(R.id.placementQuestionPrompt))
                .setText(question.getPrompt());
        String[] options = question.getOptions();
        answerGroup.clearCheck();
        for (int index = 0; index < answerButtons.length; index++) {
            answerButtons[index].setText(options[index]);
            if (answers[currentQuestion] == index) {
                answerButtons[index].setChecked(true);
            }
        }
        previousButton.setEnabled(currentQuestion > 0);
        nextButton.setText(currentQuestion == questions.size() - 1
                ? R.string.placement_submit : R.string.placement_next);
    }

    private int skillLabel(String skill) {
        switch (skill) {
            case "Grammar":
                return R.string.placement_skill_grammar;
            case "Vocabulary":
                return R.string.placement_skill_vocabulary;
            case "Reading":
                return R.string.placement_skill_reading;
            case "Sentence structure":
                return R.string.placement_skill_structure;
            default:
                return R.string.placement_skill_everyday;
        }
    }

    private void moveTo(int questionIndex) {
        if (questionIndex < 0 || questionIndex >= questions.size()) {
            return;
        }
        currentQuestion = questionIndex;
        saveProgress();
        renderQuestion();
    }

    private void saveProgress() {
        JSONArray json = new JSONArray();
        for (int answer : answers) {
            json.put(answer);
        }
        PlacementTestProgress progress = new PlacementTestProgress(
                learnerId, currentQuestion, json.toString(), System.currentTimeMillis());
        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase.getDatabase(getApplicationContext())
                        .placementTestProgressDao().save(progress);
            } catch (Exception exception) {
                Log.e(TAG, "Could not save placement test progress.", exception);
                runOnUiThread(() -> {
                    if (!saveErrorShown && !isFinishing() && !isDestroyed()) {
                        saveErrorShown = true;
                        Toast.makeText(this, R.string.placement_save_error,
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void submitTest() {
        if (submitting) {
            return;
        }
        for (int answer : answers) {
            if (answer < 0) {
                Toast.makeText(this, R.string.placement_answer_required, Toast.LENGTH_SHORT).show();
                return;
            }
        }
        final PlacementScoring.Result score;
        try {
            score = PlacementScoring.score(questions, answers);
        } catch (IllegalArgumentException exception) {
            Toast.makeText(this, R.string.placement_answer_required, Toast.LENGTH_SHORT).show();
            return;
        }

        submitting = true;
        nextButton.setEnabled(false);
        previousButton.setEnabled(false);
        if (getIntent().getBooleanExtra(EXTRA_REASSESSMENT, false)) {
            prepareReassessmentDecision(score);
            return;
        }
        persistPlacementResult(score, false, false);
    }

    private void prepareReassessmentDecision(PlacementScoring.Result score) {
        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                Learner learner = database.learnerDao().getById(learnerId);
                if (learner == null || Learner.LEVEL_UNASSESSED.equals(learner.getLevel())
                        || !LearningProgressionService.shouldOfferReassessment(
                        database.learnerPerformanceHistoryDao().getRecentForLevel(
                                learnerId, learner.getLevel(), 3))) {
                    throw new IllegalStateException("A reassessment is not available.");
                }
                String currentLevel = learner.getLevel();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    androidx.appcompat.app.AlertDialog dialog =
                            new androidx.appcompat.app.AlertDialog.Builder(this)
                                    .setTitle(R.string.reassessment_confirm_title)
                                    .setMessage(getString(R.string.reassessment_confirm_message,
                                            score.getLevel(), currentLevel))
                                    .setPositiveButton(R.string.reassessment_apply_level,
                                            (dialogInterface, which) ->
                                                    persistPlacementResult(score, true, true))
                                    .setNegativeButton(R.string.reassessment_keep_current,
                                            (dialogInterface, which) ->
                                                    persistPlacementResult(score, true, false))
                                    .setOnCancelListener(dialogInterface -> resetSubmitState())
                                    .create();
                    dialog.show();
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not prepare explicit learner reassessment.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        resetSubmitState();
                        Toast.makeText(this, R.string.reassessment_unavailable,
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void persistPlacementResult(PlacementScoring.Result score, boolean reassessment,
                                        boolean applyLevelChange) {
        try {
            JSONArray answersJson = new JSONArray();
            for (int answer : answers) {
                answersJson.put(answer);
            }
            JSONObject skillJson = new JSONObject();
            for (Map.Entry<String, PlacementScoring.SkillScore> entry
                    : score.getSkillScores().entrySet()) {
                JSONObject skill = new JSONObject();
                skill.put("correct", entry.getValue().getCorrect());
                skill.put("total", entry.getValue().getTotal());
                skillJson.put(entry.getKey(), skill);
            }
            PlacementTestResult result = new PlacementTestResult(
                    0, learnerId, score.getLevel(), score.getCorrect(), score.getTotal(),
                    answersJson.toString(), skillJson.toString(), System.currentTimeMillis());
            DatabaseExecutor.get().execute(() -> {
                try {
                    AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                    long resultId = database.runInTransaction(() -> {
                        long insertedId = database.placementTestResultDao().insert(result);
                        if (reassessment) {
                            LearningProgressionService.recordReassessment(
                                    database, learnerId, score.getLevel(), (int) insertedId,
                                    score.getPercentage(), applyLevelChange);
                        } else {
                            LearningProgressionService.recordInitialPlacement(
                                    database, learnerId, score.getLevel(), (int) insertedId,
                                    score.getPercentage());
                        }
                        database.placementTestProgressDao().deleteByLearner(learnerId);
                        return insertedId;
                    });
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            Intent intent = new Intent(this, PlacementResultActivity.class);
                            intent.putExtra(PlacementResultActivity.EXTRA_RESULT_ID, (int) resultId);
                            startActivity(intent);
                            finish();
                        }
                    });
                } catch (Exception exception) {
                    Log.e(TAG, "Could not persist placement or reassessment result.", exception);
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            resetSubmitState();
                            Toast.makeText(this, R.string.placement_save_error,
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }
            });
        } catch (JSONException exception) {
            Log.e(TAG, "Could not encode placement result.", exception);
            resetSubmitState();
            Toast.makeText(this, R.string.placement_save_error, Toast.LENGTH_LONG).show();
        }
    }

    private void resetSubmitState() {
        submitting = false;
        nextButton.setEnabled(true);
        previousButton.setEnabled(true);
    }
}
