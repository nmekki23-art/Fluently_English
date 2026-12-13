package com.miashs.fluentlyenglish;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.miashs.fluentlyenglish.auth.SessionManager;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;
import com.miashs.fluentlyenglish.data.entity.Lesson;
import com.miashs.fluentlyenglish.data.entity.PlacementTestResult;
import com.miashs.fluentlyenglish.learning.PlacementLearningPath;
import com.miashs.fluentlyenglish.learning.PlacementQuestion;
import com.miashs.fluentlyenglish.learning.PlacementQuestionBank;

import org.json.JSONObject;
import org.json.JSONArray;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PlacementResultActivity extends AppCompatActivity {

    public static final String EXTRA_RESULT_ID = "placement_result_id";
    private static final String TAG = "PlacementResult";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_placement_result);
        int resultId = getIntent().getIntExtra(EXTRA_RESULT_ID, -1);
        int learnerId = new SessionManager(this).getCurrentLearnerId();
        if (resultId <= 0 || learnerId <= 0) {
            showLoadError();
            return;
        }

        MaterialButton journeyButton = findViewById(R.id.placementStartJourneyButton);
        MaterialButton reviewButton = findViewById(R.id.placementReviewButton);
        MaterialButton retakeButton = findViewById(R.id.placementRetakeButton);
        journeyButton.setEnabled(false);
        reviewButton.setEnabled(false);
        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                PlacementTestResult result = database.placementTestResultDao()
                        .getById(resultId, learnerId);
                if (result == null) {
                    runOnUiThread(this::showLoadError);
                    return;
                }
                List<Lesson> availableLessons = database.lessonDao()
                        .getPublished(result.getLevel(), "en");
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    renderResult(result, availableLessons);
                    journeyButton.setEnabled(true);
                    reviewButton.setEnabled(true);
                    journeyButton.setOnClickListener(view -> {
                        Intent intent = new Intent(this, MainActivity.class);
                        intent.putExtra(MainActivity.EXTRA_PLACEMENT_LEVEL, result.getLevel());
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                        startActivity(intent);
                        finish();
                    });
                    reviewButton.setOnClickListener(view -> {
                        Intent intent = new Intent(this, PlacementReviewActivity.class);
                        intent.putExtra(EXTRA_RESULT_ID, resultId);
                        startActivity(intent);
                    });
                    retakeButton.setOnClickListener(view -> {
                        Intent intent = new Intent(this, PlacementTestActivity.class);
                        intent.putExtra(PlacementTestActivity.EXTRA_RETAKE, true);
                        startActivity(intent);
                        finish();
                    });
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not load placement result or recommendations.", exception);
                runOnUiThread(this::showLoadError);
            }
        });
    }

    private void renderResult(PlacementTestResult result, List<Lesson> availableLessons) {
        ((TextView) findViewById(R.id.placementResultLevel))
                .setText(getString(R.string.placement_result_level, result.getLevel()));
        ((TextView) findViewById(R.id.placementResultScore))
                .setText(getString(R.string.placement_result_score,
                        Math.round(result.getCorrectCount() * 100f / result.getTotalCount())));
        ((TextView) findViewById(R.id.placementResultCounts))
                .setText(getString(R.string.placement_result_counts, result.getCorrectCount(),
                        result.getTotalCount() - result.getCorrectCount(), result.getTotalCount()));

        try {
            renderLevelScores(result.getAnswersJson());
            JSONObject scores = new JSONObject(result.getSkillScoresJson());
            LinearLayout container = findViewById(R.id.placementSkillScores);
            List<SkillResult> parsed = new ArrayList<>();
            String[] skills = {"Grammar", "Vocabulary", "Reading", "Sentence structure",
                    "Everyday English"};
            for (String skill : skills) {
                JSONObject value = scores.getJSONObject(skill);
                SkillResult skillResult = new SkillResult(skill, value.getInt("correct"),
                        value.getInt("total"));
                parsed.add(skillResult);
                addSkillView(container, skillResult);
            }

            Collections.sort(parsed, (first, second) ->
                    Integer.compare(first.getPercentage(), second.getPercentage()));
            SkillResult weakest = parsed.get(0);
            SkillResult strongest = parsed.get(parsed.size() - 1);
            ((TextView) findViewById(R.id.placementStrengths)).setText(
                    getString(R.string.placement_strength_summary,
                            getString(R.string.placement_strengths, getString(skillLabel(strongest.name))),
                            getString(R.string.placement_focus, getString(skillLabel(weakest.name)))));
            String recommendation = getString(R.string.placement_path_recommendation,
                    result.getLevel(), getString(skillLabel(weakest.name)));
            List<Lesson> lessons = PlacementLearningPath.prioritize(
                    availableLessons, result.getLevel(), weakest.name);
            if (lessons == null || lessons.isEmpty()) {
                recommendation = getString(R.string.placement_path_no_lessons, recommendation,
                        getString(R.string.placement_no_lessons));
            } else {
                recommendation = getString(R.string.placement_path_with_lesson, recommendation,
                        getString(R.string.placement_recommended_lesson, lessons.get(0).getTitle()));
            }
            ((TextView) findViewById(R.id.placementPathRecommendation))
                    .setText(recommendation);
        } catch (Exception exception) {
            Log.e(TAG, "Could not render placement skill scores.", exception);
            showLoadError();
        }
    }

    private void renderLevelScores(String answersJson) throws Exception {
        JSONArray answers = new JSONArray(answersJson);
        StringBuilder text = new StringBuilder(
                getString(R.string.placement_threshold_explanation));
        String[] levels = {"A1", "A2", "B1", "B2"};
        List<PlacementQuestion> questions = PlacementQuestionBank.getQuestions();
        for (String level : levels) {
            int correct = 0;
            int total = 0;
            for (int index = 0; index < questions.size(); index++) {
                if (level.equals(questions.get(index).getLevel())) {
                    total++;
                    if (answers.optInt(index, -1) == questions.get(index).getCorrectOption()) {
                        correct++;
                    }
                }
            }
            text.append("\n").append(getString(R.string.placement_level_score, level,
                    correct, total));
        }
        ((TextView) findViewById(R.id.placementLevelScores)).setText(text);
    }

    private void addSkillView(LinearLayout container, SkillResult result) {
        TextView label = new TextView(this);
        label.setText(getString(R.string.placement_skill_score, getString(skillLabel(result.name)),
                result.correct, result.total, result.getPercentage()));
        label.setTextColor(getColor(R.color.auth_text));
        label.setTextSize(14);
        label.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        labelParams.topMargin = dp(8);
        container.addView(label, labelParams);

        LinearProgressIndicator progress = new LinearProgressIndicator(this);
        progress.setMax(100);
        progress.setProgressCompat(result.getPercentage(), false);
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(7));
        progressParams.topMargin = dp(5);
        container.addView(progress, progressParams);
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

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void showLoadError() {
        if (!isFinishing() && !isDestroyed()) {
            Toast.makeText(this, R.string.placement_result_load_error, Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private static final class SkillResult {
        private final String name;
        private final int correct;
        private final int total;

        SkillResult(String name, int correct, int total) {
            this.name = name;
            this.correct = correct;
            this.total = total;
        }

        int getPercentage() {
            return Math.round(correct * 100f / total);
        }
    }
}
