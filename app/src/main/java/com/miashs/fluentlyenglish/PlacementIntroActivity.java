package com.miashs.fluentlyenglish;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.miashs.fluentlyenglish.auth.SessionManager;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;
import com.miashs.fluentlyenglish.data.entity.PlacementTestProgress;

public class PlacementIntroActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_placement_intro);

        MaterialButton startButton = findViewById(R.id.placementStartButton);
        TextView resumeHint = findViewById(R.id.placementResumeHint);
        findViewById(R.id.placementIntroBack).setOnClickListener(view -> finish());
        startButton.setOnClickListener(view -> {
            startButton.setEnabled(false);
            startActivity(new Intent(this, PlacementTestActivity.class));
            finish();
        });

        int learnerId = new SessionManager(this).getCurrentLearnerId();
        if (learnerId <= 0) {
            finish();
            return;
        }
        DatabaseExecutor.get().execute(() -> {
            try {
                PlacementTestProgress progress = AppDatabase.getDatabase(getApplicationContext())
                        .placementTestProgressDao().getByLearner(learnerId);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (progress != null) {
                        startButton.setText(R.string.placement_resume);
                        resumeHint.setVisibility(View.VISIBLE);
                        resumeHint.setText(R.string.placement_resume_hint);
                    }
                });
            } catch (Exception exception) {
                android.util.Log.e("PlacementIntro", "Could not check saved placement progress.",
                        exception);
            }
        });
    }
}
