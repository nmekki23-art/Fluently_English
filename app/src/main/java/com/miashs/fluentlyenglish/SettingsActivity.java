package com.miashs.fluentlyenglish;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;

import com.miashs.fluentlyenglish.auth.SessionManager;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;
import com.miashs.fluentlyenglish.data.entity.StudyReminderPreference;
import com.miashs.fluentlyenglish.reminders.ReminderNotifications;
import com.miashs.fluentlyenglish.reminders.ReminderScheduler;

public class SettingsActivity extends AppCompatActivity {

    private static final String PERMISSION_PREFERENCES = "notification_permission";
    private static final String KEY_PERMISSION_REQUESTED = "requested";
    private static final int DEFAULT_HOUR = 19;
    private static final int DEFAULT_MINUTE = 0;
    private static final int DEFAULT_DAYS_MASK = 0x3e;
    private static final int[] DAY_VIEW_IDS = {
            R.id.reminderDaySunday,
            R.id.reminderDayMonday,
            R.id.reminderDayTuesday,
            R.id.reminderDayWednesday,
            R.id.reminderDayThursday,
            R.id.reminderDayFriday,
            R.id.reminderDaySaturday
    };

    private SessionManager sessionManager;
    private MaterialSwitch reminderEnabledSwitch;
    private MaterialButton reminderTimeButton;
    private MaterialButton reminderSaveButton;
    private MaterialButton reminderPermissionButton;
    private MaterialButton languageSelector;
    private TextView reminderStatusText;
    private CheckBox[] dayCheckboxes;
    private ActivityResultLauncher<String> notificationPermissionLauncher;
    private int reminderHour = DEFAULT_HOUR;
    private int reminderMinute = DEFAULT_MINUTE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_settings);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.settingsRoot),
                (view, insets) -> {
                    Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    view.setPadding(systemBars.left, systemBars.top, systemBars.right,
                            systemBars.bottom);
                    return insets;
                });

        sessionManager = new SessionManager(this);
        reminderEnabledSwitch = findViewById(R.id.reminderEnabledSwitch);
        reminderTimeButton = findViewById(R.id.reminderTimeButton);
        reminderSaveButton = findViewById(R.id.reminderSaveButton);
        reminderPermissionButton = findViewById(R.id.reminderPermissionButton);
        languageSelector = findViewById(R.id.languageSelector);
        reminderStatusText = findViewById(R.id.reminderStatusText);
        dayCheckboxes = new CheckBox[DAY_VIEW_IDS.length];
        for (int index = 0; index < DAY_VIEW_IDS.length; index++) {
            dayCheckboxes[index] = findViewById(DAY_VIEW_IDS[index]);
        }

        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> updateReminderStatus(granted)
        );
        ReminderNotifications.createChannel(this);
        findViewById(R.id.backButton).setOnClickListener(view -> finish());
        findViewById(R.id.settingsLogoutButton).setOnClickListener(view -> logout());
        reminderTimeButton.setOnClickListener(view -> showTimePicker());
        reminderSaveButton.setOnClickListener(view -> saveReminderSettings());
        reminderPermissionButton.setOnClickListener(view -> handleNotificationPermissionAction());
        String currentLanguage = AppLanguage.getSavedLanguage(this);
        languageSelector.setText(AppLanguage.ARABIC.equals(currentLanguage)
                ? R.string.language_arabic : R.string.language_english);
        languageSelector.setOnClickListener(view -> showLanguagePicker());

        reminderHour = DEFAULT_HOUR;
        reminderMinute = DEFAULT_MINUTE;
        setDaysMask(DEFAULT_DAYS_MASK);
        updateTimeButton();
        updatePermissionButton();
        loadReminderSettings();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (reminderStatusText != null) {
            updatePermissionButton();
            if (ReminderNotifications.canPostNotifications(this)
                    && reminderEnabledSwitch.isChecked()) {
                reminderStatusText.setText(getString(
                        R.string.reminder_status_enabled, formattedTime()));
            } else if (reminderEnabledSwitch.isChecked()) {
                reminderStatusText.setText(R.string.reminder_status_permission_needed);
            }
        }
    }

    private void loadReminderSettings() {
        int learnerId = sessionManager.getCurrentLearnerId();
        if (learnerId <= 0) {
            reminderStatusText.setText(R.string.reminder_status_load_error);
            return;
        }
        reminderSaveButton.setEnabled(false);
        DatabaseExecutor.get().execute(() -> {
            try {
                StudyReminderPreference preference = AppDatabase.getDatabase(getApplicationContext())
                        .studyReminderPreferenceDao().getByLearner(learnerId);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (preference != null) {
                        reminderHour = preference.getHour();
                        reminderMinute = preference.getMinute();
                        reminderEnabledSwitch.setChecked(preference.isEnabled());
                        setDaysMask(preference.getStudyDaysMask());
                    }
                    updateTimeButton();
                    updateReminderStatus(ReminderNotifications.canPostNotifications(this));
                    reminderSaveButton.setEnabled(true);
                });
            } catch (Exception exception) {
                android.util.Log.e("SettingsActivity", "Could not load reminder settings.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        reminderStatusText.setText(R.string.reminder_status_load_error);
                        reminderSaveButton.setEnabled(false);
                    }
                });
            }

        });
    }

    private void showLanguagePicker() {
        int selectedLanguage = AppLanguage.ARABIC.equals(AppLanguage.getSavedLanguage(this))
                ? 1 : 0;
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(R.string.settings_language)
                .setSingleChoiceItems(R.array.app_languages, selectedLanguage,
                        (dialog, selection) -> {
                            dialog.dismiss();
                            savePreferredLanguage(selection == 1
                                    ? AppLanguage.ARABIC : AppLanguage.ENGLISH);
                        })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private void savePreferredLanguage(String languageTag) {
        int learnerId = sessionManager.getCurrentLearnerId();
        if (learnerId <= 0) {
            Toast.makeText(this, R.string.profile_load_error, Toast.LENGTH_LONG).show();
            return;
        }
        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase database = AppDatabase.getDatabase(getApplicationContext());
                com.miashs.fluentlyenglish.data.entity.Learner learner =
                        database.learnerDao().getById(learnerId);
                if (learner == null) {
                    throw new IllegalStateException("Learner account no longer exists.");
                }
                com.miashs.fluentlyenglish.data.entity.Learner updated =
                        new com.miashs.fluentlyenglish.data.entity.Learner(
                                learner.getLearnerId(), learner.getName(), learner.getAge(),
                                learner.getLevel(), learner.getEmail(), learner.getPasswordHash(),
                                learner.getPasswordSalt(), learner.getRole(), languageTag,
                                learner.getCreatedAt());
                if (database.learnerDao().update(updated) != 1) {
                    throw new IllegalStateException("Preferred language update did not succeed.");
                }
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        AppLanguage.setLanguage(this, languageTag);
                    }
                });
            } catch (Exception exception) {
                android.util.Log.e("SettingsActivity",
                        "Could not save preferred application language.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(this, R.string.profile_load_error,
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void saveReminderSettings() {
        int learnerId = sessionManager.getCurrentLearnerId();
        if (learnerId <= 0) {
            reminderStatusText.setText(R.string.reminder_save_error);
            return;
        }
        int daysMask = getSelectedDaysMask();
        if (reminderEnabledSwitch.isChecked() && daysMask == 0) {
            Toast.makeText(this, R.string.reminder_days_required, Toast.LENGTH_SHORT).show();
            return;
        }

        reminderSaveButton.setEnabled(false);
        StudyReminderPreference preference = new StudyReminderPreference(
                learnerId,
                reminderEnabledSwitch.isChecked(),
                reminderHour,
                reminderMinute,
                daysMask,
                System.currentTimeMillis()
        );
        DatabaseExecutor.get().execute(() -> {
            try {
                AppDatabase.getDatabase(getApplicationContext())
                        .studyReminderPreferenceDao().save(preference);
                if (preference.isEnabled()) {
                    ReminderScheduler.schedule(this, learnerId, reminderHour, reminderMinute, daysMask);
                } else {
                    ReminderScheduler.cancel(this, learnerId);
                }
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    reminderSaveButton.setEnabled(true);
                    updateReminderStatus(ReminderNotifications.canPostNotifications(this));
                    Toast.makeText(this, R.string.reminder_saved, Toast.LENGTH_SHORT).show();
                    if (preference.isEnabled()) {
                        requestNotificationPermissionIfNeeded();
                    }
                });
            } catch (Exception exception) {
                android.util.Log.e("SettingsActivity", "Could not save reminder settings.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        reminderSaveButton.setEnabled(true);
                        reminderStatusText.setText(R.string.reminder_save_error);
                    }
                });
            }
        });
    }

    private void showTimePicker() {
        TimePickerDialog dialog = new TimePickerDialog(
                this,
                (picker, hour, minute) -> {
                    reminderHour = hour;
                    reminderMinute = minute;
                    updateTimeButton();
                    if (reminderEnabledSwitch.isChecked()) {
                        reminderStatusText.setText(getString(
                                R.string.reminder_status_enabled, formattedTime()));
                    }
                },
                reminderHour,
                reminderMinute,
                DateFormat.is24HourFormat(this)
        );
        dialog.setTitle(R.string.reminder_time_picker_title);
        dialog.show();
    }

    private void updateTimeButton() {
        reminderTimeButton.setText(formattedTime());
    }

    private String formattedTime() {
        java.text.DateFormat format = DateFormat.getTimeFormat(this);
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.set(java.util.Calendar.HOUR_OF_DAY, reminderHour);
        calendar.set(java.util.Calendar.MINUTE, reminderMinute);
        return getString(R.string.reminder_time_format, format.format(calendar.getTime()));
    }

    private void setDaysMask(int daysMask) {
        for (int index = 0; index < dayCheckboxes.length; index++) {
            dayCheckboxes[index].setChecked((daysMask & (1 << index)) != 0);
        }
    }

    private int getSelectedDaysMask() {
        int mask = 0;
        for (int index = 0; index < dayCheckboxes.length; index++) {
            if (dayCheckboxes[index].isChecked()) {
                mask |= 1 << index;
            }
        }
        return mask;
    }

    private void updateReminderStatus(boolean notificationsAllowed) {
        if (!reminderEnabledSwitch.isChecked()) {
            reminderStatusText.setText(R.string.reminder_status_disabled);
        } else if (!notificationsAllowed) {
            reminderStatusText.setText(R.string.reminder_status_permission_needed);
        } else {
            reminderStatusText.setText(getString(
                    R.string.reminder_status_enabled, formattedTime()));
        }
        updatePermissionButton();
    }

    private void updatePermissionButton() {
        if (Build.VERSION.SDK_INT < 33) {
            reminderPermissionButton.setVisibility(android.view.View.GONE);
            return;
        }
        boolean granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        reminderPermissionButton.setVisibility(granted ? android.view.View.GONE : android.view.View.VISIBLE);
        SharedPreferences preferences = getSharedPreferences(PERMISSION_PREFERENCES, MODE_PRIVATE);
        boolean alreadyRequested = preferences.getBoolean(KEY_PERMISSION_REQUESTED, false);
        reminderPermissionButton.setText(alreadyRequested
                ? R.string.reminder_permission_settings
                : R.string.reminder_permission_allow);
    }

    private void handleNotificationPermissionAction() {
        if (Build.VERSION.SDK_INT < 33 || ReminderNotifications.canPostNotifications(this)) {
            return;
        }
        SharedPreferences preferences = getSharedPreferences(PERMISSION_PREFERENCES, MODE_PRIVATE);
        if (!preferences.getBoolean(KEY_PERMISSION_REQUESTED, false)) {
            preferences.edit().putBoolean(KEY_PERMISSION_REQUESTED, true).apply();
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            startActivity(intent);
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 && !ReminderNotifications.canPostNotifications(this)) {
            handleNotificationPermissionAction();
        }
    }

    private void logout() {
        new SessionManager(this).clearSession();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
