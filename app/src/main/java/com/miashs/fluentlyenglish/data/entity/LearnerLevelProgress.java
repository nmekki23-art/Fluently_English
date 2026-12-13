package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "learner_level_progress",
        foreignKeys = @ForeignKey(
                entity = Learner.class,
                parentColumns = "learnerId",
                childColumns = "learnerId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {
                @Index("learnerId"),
                @Index(value = {"learnerId", "level"}, unique = true)
        }
)
public class LearnerLevelProgress {

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_READY = "READY";
    public static final String STATUS_COMPLETED = "COMPLETED";

    @PrimaryKey(autoGenerate = true)
    private int id;
    private int learnerId;
    private String level;
    private int totalRequiredLessons;
    private int completedLessons;
    private int completionPercentage;
    private boolean advancementTestUnlocked;
    private boolean advancementTestPassed;
    private int bestAdvancementScore;
    private long startedAt;
    private Long completedAt;
    private String status;

    public LearnerLevelProgress(int id, int learnerId, String level,
                                int totalRequiredLessons, int completedLessons,
                                int completionPercentage, boolean advancementTestUnlocked,
                                boolean advancementTestPassed, int bestAdvancementScore,
                                long startedAt, Long completedAt, String status) {
        this.id = id;
        this.learnerId = learnerId;
        this.level = level;
        this.totalRequiredLessons = totalRequiredLessons;
        this.completedLessons = completedLessons;
        this.completionPercentage = completionPercentage;
        this.advancementTestUnlocked = advancementTestUnlocked;
        this.advancementTestPassed = advancementTestPassed;
        this.bestAdvancementScore = bestAdvancementScore;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
        this.status = status;
    }

    public int getId() { return id; }
    public int getLearnerId() { return learnerId; }
    public String getLevel() { return level; }
    public int getTotalRequiredLessons() { return totalRequiredLessons; }
    public int getCompletedLessons() { return completedLessons; }
    public int getCompletionPercentage() { return completionPercentage; }
    public boolean isAdvancementTestUnlocked() { return advancementTestUnlocked; }
    public boolean isAdvancementTestPassed() { return advancementTestPassed; }
    public int getBestAdvancementScore() { return bestAdvancementScore; }
    public long getStartedAt() { return startedAt; }
    public Long getCompletedAt() { return completedAt; }
    public String getStatus() { return status; }
}
