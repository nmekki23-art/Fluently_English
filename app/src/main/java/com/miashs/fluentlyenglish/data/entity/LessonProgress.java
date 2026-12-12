package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "lesson_progress",
        foreignKeys = {
                @ForeignKey(
                        entity = Learner.class,
                        parentColumns = "learnerId",
                        childColumns = "learnerId",
                        onDelete = ForeignKey.CASCADE
                ),
                @ForeignKey(
                        entity = Lesson.class,
                        parentColumns = "lessonId",
                        childColumns = "lessonId",
                        onDelete = ForeignKey.CASCADE
                )
        },
        indices = {
                @Index(value = {"learnerId"}),
                @Index(value = {"lessonId"}),
                @Index(value = {"learnerId", "lessonId"}, unique = true)
        }
)
public class LessonProgress {

    @PrimaryKey(autoGenerate = true)
    private int progressId;

    private int learnerId;
    private int lessonId;
    private boolean completed;
    private long lastViewedAt;
    private Long completedAt;

    public LessonProgress(int progressId, int learnerId, int lessonId,
                          boolean completed, long lastViewedAt, Long completedAt) {
        this.progressId = progressId;
        this.learnerId = learnerId;
        this.lessonId = lessonId;
        this.completed = completed;
        this.lastViewedAt = lastViewedAt;
        this.completedAt = completedAt;
    }

    public int getProgressId() {
        return progressId;
    }

    public int getLearnerId() {
        return learnerId;
    }

    public int getLessonId() {
        return lessonId;
    }

    public boolean isCompleted() {
        return completed;
    }

    public long getLastViewedAt() {
        return lastViewedAt;
    }

    public Long getCompletedAt() {
        return completedAt;
    }
}
