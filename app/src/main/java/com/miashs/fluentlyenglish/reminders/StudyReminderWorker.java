package com.miashs.fluentlyenglish.reminders;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.miashs.fluentlyenglish.auth.SessionManager;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;
import com.miashs.fluentlyenglish.data.entity.StudyReminderPreference;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public class StudyReminderWorker extends Worker {

    private static final String TAG = "StudyReminderWorker";
    public static final String INPUT_LEARNER_ID = "learner_id";

    public StudyReminderWorker(@NonNull Context context, @NonNull WorkerParameters parameters) {
        super(context, parameters);
    }

    @NonNull
    @Override
    public Result doWork() {
        int learnerId = getInputData().getInt(INPUT_LEARNER_ID, -1);
        if (learnerId <= 0) {
            return Result.failure();
        }

        AtomicReference<StudyReminderPreference> preference = new AtomicReference<>();
        AtomicReference<Exception> databaseError = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        DatabaseExecutor.get().execute(() -> {
            try {
                preference.set(AppDatabase.getDatabase(getApplicationContext())
                        .studyReminderPreferenceDao().getByLearner(learnerId));
            } catch (Exception exception) {
                databaseError.set(exception);
            } finally {
                latch.countDown();
            }
        });

        try {
            if (!latch.await(30, TimeUnit.SECONDS)) {
                return Result.retry();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return Result.retry();
        }
        if (databaseError.get() != null) {
            Log.e(TAG, "Could not load study reminder preferences.", databaseError.get());
            return Result.retry();
        }

        StudyReminderPreference savedPreference = preference.get();
        if (savedPreference == null || !savedPreference.isEnabled()) {
            return Result.success();
        }

        SessionManager sessionManager = new SessionManager(getApplicationContext());
        if (sessionManager.getCurrentLearnerId() == learnerId) {
            ReminderNotifications.showStudyReminder(getApplicationContext(), learnerId);
        }
        ReminderScheduler.scheduleNext(
                getApplicationContext(),
                learnerId,
                savedPreference.getHour(),
                savedPreference.getMinute(),
                savedPreference.getStudyDaysMask()
        );
        return Result.success();
    }

    public static Data inputFor(int learnerId) {
        return new Data.Builder().putInt(INPUT_LEARNER_ID, learnerId).build();
    }
}
