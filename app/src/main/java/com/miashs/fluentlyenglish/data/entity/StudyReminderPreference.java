package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "study_reminder_preferences",
        foreignKeys = @ForeignKey(
                entity = Learner.class,
                parentColumns = "learnerId",
                childColumns = "learnerId",
                onDelete = ForeignKey.CASCADE
        )
)
public class StudyReminderPreference {

    @PrimaryKey
    private int learnerId;

    private boolean enabled;
    private int hour;
    private int minute;
    private int studyDaysMask;
    private long updatedAt;

    public StudyReminderPreference(int learnerId, boolean enabled, int hour, int minute,
                                   int studyDaysMask, long updatedAt) {
        this.learnerId = learnerId;
        this.enabled = enabled;
        this.hour = hour;
        this.minute = minute;
        this.studyDaysMask = studyDaysMask;
        this.updatedAt = updatedAt;
    }

    public int getLearnerId() {
        return learnerId;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getHour() {
        return hour;
    }

    public int getMinute() {
        return minute;
    }

    public int getStudyDaysMask() {
        return studyDaysMask;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }
}
