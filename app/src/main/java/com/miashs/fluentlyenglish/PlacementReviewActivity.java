package com.miashs.fluentlyenglish;

import android.os.Bundle;
import android.util.Log;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;
import com.miashs.fluentlyenglish.auth.SessionManager;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;
import com.miashs.fluentlyenglish.data.entity.PlacementTestResult;
import com.miashs.fluentlyenglish.learning.PlacementQuestion;
import com.miashs.fluentlyenglish.learning.PlacementQuestionBank;

import org.json.JSONArray;

public class PlacementReviewActivity extends AppCompatActivity {

    private static final String TAG = "PlacementReview";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_placement_review);
        int resultId = getIntent().getIntExtra(PlacementResultActivity.EXTRA_RESULT_ID, -1);
        int learnerId = new SessionManager(this).getCurrentLearnerId();
        DatabaseExecutor.get().execute(() -> {
            try {
                PlacementTestResult result = AppDatabase.getDatabase(getApplicationContext())
                        .placementTestResultDao().getById(resultId, learnerId);
                if (result == null) {
                    runOnUiThread(this::showError);
                    return;
                }
                JSONArray answers = new JSONArray(result.getAnswersJson());
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        renderAnswers(answers);
                    }
                });
            } catch (Exception exception) {
                Log.e(TAG, "Could not load placement answer review.", exception);
                runOnUiThread(this::showError);
            }
        });
    }

    private void renderAnswers(JSONArray answers) {
        LinearLayout list = findViewById(R.id.placementReviewList);
        for (int index = 0; index < PlacementQuestionBank.getQuestions().size(); index++) {
            PlacementQuestion question = PlacementQuestionBank.getQuestions().get(index);
            int answerIndex = answers.optInt(index, -1);
            String[] options = question.getOptions();
            MaterialCardView card = new MaterialCardView(this);
            card.setCardBackgroundColor(getColor(R.color.dashboard_surface));
            card.setRadius(dp(18));
            card.setStrokeWidth(dp(1));
            card.setStrokeColor(getColor(R.color.dashboard_border));
            LinearLayout content = new LinearLayout(this);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setPadding(dp(16), dp(14), dp(16), dp(14));

            TextView prompt = text(question.getLevel() + " · " + question.getPrompt(), true);
            content.addView(prompt);
            String selectedAnswer = answerIndex >= 0 && answerIndex < options.length
                    ? options[answerIndex] : getString(R.string.placement_no_answer);
            content.addView(text(getString(R.string.placement_review_answer, selectedAnswer), false));
            if (answerIndex != question.getCorrectOption()) {
                content.addView(text(getString(R.string.placement_review_correct,
                        options[question.getCorrectOption()]), false));
            }
            card.addView(content);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = dp(10);
            list.addView(card, params);
        }
    }

    private TextView text(String value, boolean bold) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextColor(getColor(bold ? R.color.auth_text : R.color.auth_secondary_text));
        text.setTextSize(bold ? 16 : 14);
        if (bold) {
            text.setTypeface(null, android.graphics.Typeface.BOLD);
        } else {
            text.setPadding(0, dp(7), 0, 0);
        }
        return text;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void showError() {
        if (!isFinishing() && !isDestroyed()) {
            Toast.makeText(this, R.string.placement_result_load_error, Toast.LENGTH_LONG).show();
            finish();
        }
    }
}
