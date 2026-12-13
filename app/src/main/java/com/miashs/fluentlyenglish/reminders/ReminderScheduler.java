package com.miashs.fluentlyenglish.reminders;

import android.content.Context;

import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

public final class ReminderScheduler {

    private ReminderScheduler() {
    }

    public static String workName(int learnerId) {
        return "study-reminder-" + learnerId;
    }

    public static void schedule(Context context, int learnerId, int hour, int minute,
                                int studyDaysMask) {
        enqueue(context, learnerId, hour, minute, studyDaysMask, ExistingWorkPolicy.REPLACE);
    }

    public static void scheduleNext(Context context, int learnerId, int hour, int minute,
                                    int studyDaysMask) {
        enqueue(context, learnerId, hour, minute, studyDaysMask,
                ExistingWorkPolicy.APPEND_OR_REPLACE);
    }

    private static void enqueue(Context context, int learnerId, int hour, int minute,
                                int studyDaysMask, ExistingWorkPolicy policy) {
        long nextTime = StudyReminderTime.nextOccurrence(
                System.currentTimeMillis(), hour, minute, studyDaysMask);
        long delay = Math.max(0, nextTime - System.currentTimeMillis());
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(StudyReminderWorker.class)
                .setInputData(StudyReminderWorker.inputFor(learnerId))
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .build();
        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork(workName(learnerId), policy, request);
    }

    public static void cancel(Context context, int learnerId) {
        WorkManager.getInstance(context.getApplicationContext())
                .cancelUniqueWork(workName(learnerId));
    }
}
