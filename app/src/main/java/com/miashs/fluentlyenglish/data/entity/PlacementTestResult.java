package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "placement_test_results",
        foreignKeys = @ForeignKey(
                entity = Learner.class,
                parentColumns = "learnerId",
                childColumns = "learnerId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index(value = {"learnerId", "completedAt"})}
)
public class PlacementTestResult {

    @PrimaryKey(autoGenerate = true)
    private int resultId;
    private int learnerId;
    private String level;
    private int correctCount;
    private int totalCount;
    private String answersJson;
    private String skillScoresJson;
    private long completedAt;

    public PlacementTestResult(int resultId, int learnerId, String level, int correctCount,
                               int totalCount, String answersJson, String skillScoresJson,
                               long completedAt) {
        this.resultId = resultId;
        this.learnerId = learnerId;
        this.level = level;
        this.correctCount = correctCount;
        this.totalCount = totalCount;
        this.answersJson = answersJson;
        this.skillScoresJson = skillScoresJson;
        this.completedAt = completedAt;
    }

    public int getResultId() {
        return resultId;
    }

    public int getLearnerId() {
        return learnerId;
    }

    public String getLevel() {
        return level;
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public String getAnswersJson() {
        return answersJson;
    }

    public String getSkillScoresJson() {
        return skillScoresJson;
    }

    public long getCompletedAt() {
        return completedAt;
    }
}
