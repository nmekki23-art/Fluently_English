package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "learner_level_history",
        foreignKeys = @ForeignKey(
                entity = Learner.class,
                parentColumns = "learnerId",
                childColumns = "learnerId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {
                @Index("learnerId"),
                @Index(value = {"learnerId", "changedAt"})
        }
)
public class LearnerLevelHistory {

    @PrimaryKey(autoGenerate = true)
    private int id;
    private int learnerId;
    private String previousLevel;
    private String newLevel;
    private String changeType;
    private Integer assessmentAttemptId;
    private Integer score;
    private long changedAt;

    public LearnerLevelHistory(int id, int learnerId, String previousLevel, String newLevel,
                               String changeType, Integer assessmentAttemptId, Integer score,
                               long changedAt) {
        this.id = id;
        this.learnerId = learnerId;
        this.previousLevel = previousLevel;
        this.newLevel = newLevel;
        this.changeType = changeType;
        this.assessmentAttemptId = assessmentAttemptId;
        this.score = score;
        this.changedAt = changedAt;
    }

    public int getId() { return id; }
    public int getLearnerId() { return learnerId; }
    public String getPreviousLevel() { return previousLevel; }
    public String getNewLevel() { return newLevel; }
    public String getChangeType() { return changeType; }
    public Integer getAssessmentAttemptId() { return assessmentAttemptId; }
    public Integer getScore() { return score; }
    public long getChangedAt() { return changedAt; }
}
