package com.miashs.fluentlyenglish.reminders;

import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.Espresso;
import androidx.test.espresso.action.ViewActions;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import com.miashs.fluentlyenglish.MainActivity;
import com.miashs.fluentlyenglish.R;
import com.miashs.fluentlyenglish.SettingsActivity;
import com.miashs.fluentlyenglish.auth.SessionManager;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;
import com.miashs.fluentlyenglish.data.entity.Learner;
import com.miashs.fluentlyenglish.data.entity.StudyReminderPreference;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

@RunWith(AndroidJUnit4.class)
public class StudyReminderIntegrationTest {

    @Test
    public void persistsLearnerPreferencesAndRestoresSettingsUi() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        AppDatabase database = AppDatabase.getDatabase(context);
        int learnerId = createLearner(database);
        SessionManager sessions = new SessionManager(context);
        sessions.saveSession(learnerId);
        try {
            StudyReminderPreference preference = new StudyReminderPreference(
                    learnerId, true, 20, 15, 0x22, System.currentTimeMillis());
            DatabaseExecutor.get().submit(() ->
                    database.studyReminderPreferenceDao().save(preference))
                    .get(30, TimeUnit.SECONDS);

            StudyReminderPreference restored = DatabaseExecutor.get().submit(() ->
                    database.studyReminderPreferenceDao().getByLearner(learnerId))
                    .get(30, TimeUnit.SECONDS);
            assertNotNull(restored);
            assertTrue(restored.isEnabled());
            assertEquals(20, restored.getHour());
            assertEquals(15, restored.getMinute());
            assertEquals(0x22, restored.getStudyDaysMask());

            try (ActivityScenario<SettingsActivity> scenario =
                         ActivityScenario.launch(SettingsActivity.class)) {
                for (int attempt = 0; attempt < 50; attempt++) {
                    boolean[] loaded = {false};
                    scenario.onActivity(activity -> {
                        com.google.android.material.materialswitch.MaterialSwitch toggle =
                                activity.findViewById(R.id.reminderEnabledSwitch);
                        loaded[0] = toggle != null && toggle.isChecked();
                    });
                    if (loaded[0]) {
                        break;
                    }
                    Thread.sleep(100);
                }
                scenario.onActivity(activity -> {
                    com.google.android.material.materialswitch.MaterialSwitch toggle =
                            activity.findViewById(R.id.reminderEnabledSwitch);
                    assertTrue(toggle.isChecked());
                    assertEquals(0x22, selectedDaysMask(activity));
                });
                Espresso.onView(withId(R.id.reminderEnabledSwitch)).perform(ViewActions.click());
                Espresso.onView(withId(R.id.reminderSaveButton)).perform(ViewActions.click());
                StudyReminderPreference disabled = waitForPreference(database, learnerId, false);
                assertNotNull(disabled);
                assertFalse(disabled.isEnabled());
                assertEquals(20, disabled.getHour());
            }
        } finally {
            sessions.clearSession();
            deleteLearner(database, learnerId);
        }
    }

    @Test
    public void schedulesUniqueWorkAndCanCancelIt() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        int learnerId = createLearner(AppDatabase.getDatabase(context));
        String workName = ReminderScheduler.workName(learnerId);
        try {
            ReminderScheduler.schedule(context, learnerId, 23, 59, 0x7f);
            List<WorkInfo> infos = WorkManager.getInstance(context)
                    .getWorkInfosForUniqueWork(workName).get(30, TimeUnit.SECONDS);
            assertEquals(1, infos.size());
            assertEquals(WorkInfo.State.ENQUEUED, infos.get(0).getState());

            ReminderScheduler.cancel(context, learnerId);
            List<WorkInfo> cancelled = WorkManager.getInstance(context)
                    .getWorkInfosForUniqueWork(workName).get(30, TimeUnit.SECONDS);
            assertEquals(WorkInfo.State.CANCELLED, cancelled.get(0).getState());
        } finally {
            ReminderScheduler.cancel(context, learnerId);
            deleteLearner(AppDatabase.getDatabase(context), learnerId);
        }
    }

    @Test
    public void createsNotificationChannelAndDashboardIntent() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        ReminderNotifications.createChannel(context);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            assertNotNull(manager.getNotificationChannel(ReminderNotifications.CHANNEL_ID));
        }
        assertEquals(MainActivity.class.getName(),
                ReminderNotifications.createDashboardIntent(context).getComponent().getClassName());
    }

    private static int createLearner(AppDatabase database) throws Exception {
        long seed = System.currentTimeMillis();
        long learnerId = DatabaseExecutor.get().submit(() -> database.learnerDao().insert(
                new Learner(0, "Reminder test", 25, "A1",
                        "reminder-" + seed + "@example.test", "hash", "salt",
                        Learner.ROLE_LEARNER, "ar", seed)))
                .get(30, TimeUnit.SECONDS);
        return (int) learnerId;
    }

    private static int selectedDaysMask(SettingsActivity activity) {
        int[] ids = {
                R.id.reminderDaySunday, R.id.reminderDayMonday, R.id.reminderDayTuesday,
                R.id.reminderDayWednesday, R.id.reminderDayThursday, R.id.reminderDayFriday,
                R.id.reminderDaySaturday
        };
        int mask = 0;
        for (int index = 0; index < ids.length; index++) {
            android.widget.CheckBox checkbox = activity.findViewById(ids[index]);
            if (checkbox.isChecked()) {
                mask |= 1 << index;
            }
        }
        return mask;
    }

    private static void deleteLearner(AppDatabase database, int learnerId) throws Exception {
        DatabaseExecutor.get().submit(() -> {
            Learner learner = database.learnerDao().getById(learnerId);
            if (learner != null) {
                database.learnerDao().delete(learner);
            }
        }).get(30, TimeUnit.SECONDS);
    }

    private static StudyReminderPreference waitForPreference(
            AppDatabase database, int learnerId, boolean enabled) throws Exception {
        StudyReminderPreference latest = null;
        for (int attempt = 0; attempt < 50; attempt++) {
            latest = DatabaseExecutor.get().submit(() ->
                    database.studyReminderPreferenceDao().getByLearner(learnerId))
                    .get(30, TimeUnit.SECONDS);
            if (latest != null && latest.isEnabled() == enabled) {
                return latest;
            }
            Thread.sleep(100);
        }
        return latest;
    }
}
