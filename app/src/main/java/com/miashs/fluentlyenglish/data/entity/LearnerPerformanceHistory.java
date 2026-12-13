package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "learner_performance_history",
        foreignKeys = @ForeignKey(
                entity = Learner.class,
                parentColumns = "learnerId",
                childColumns = "learnerId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {
                @Index(value = {"learnerId", "createdAt"}),
                @Index(value = {"learnerId", "level", "skillCategory"})
        }
)
public class LearnerPerformanceHistory {

    @PrimaryKey(autoGenerate = true)
    private int id;
    private int learnerId;
    private String level;
    private String assessmentType;
    private int assessmentId;
    private int score;
    private String skillCategory;
    private long createdAt;

    public LearnerPerformanceHistory(int id, int learnerId, String level,
                                     String assessmentType, int assessmentId, int score,
                                     String skillCategory, long createdAt) {
        this.id = id;
        this.learnerId = learnerId;
        this.level = level;
        this.assessmentType = assessmentType;
        this.assessmentId = assessmentId;
        this.score = score;
        this.skillCategory = skillCategory;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public int getLearnerId() { return learnerId; }
    public String getLevel() { return level; }
    public String getAssessmentType() { return assessmentType; }
    public int getAssessmentId() { return assessmentId; }
    public int getScore() { return score; }
    public String getSkillCategory() { return skillCategory; }
    public long getCreatedAt() { return createdAt; }
}
