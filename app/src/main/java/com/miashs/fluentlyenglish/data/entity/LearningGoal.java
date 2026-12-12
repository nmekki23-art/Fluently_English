package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "learning_goals",
        foreignKeys = @ForeignKey(
                entity = Learner.class,
                parentColumns = "learnerId",
                childColumns = "learnerId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index(value = {"learnerId", "startDate", "endDate"})}
)
public class LearningGoal {

    @PrimaryKey(autoGenerate = true)
    private int goalId;

    private int learnerId;
    private int targetLessons;
    private int targetQuizzes;
    private long startDate;
    private long endDate;
    private long createdAt;

    public LearningGoal(int goalId, int learnerId, int targetLessons, int targetQuizzes,
                        long startDate, long endDate, long createdAt) {
        this.goalId = goalId;
        this.learnerId = learnerId;
        this.targetLessons = targetLessons;
        this.targetQuizzes = targetQuizzes;
        this.startDate = startDate;
        this.endDate = endDate;
        this.createdAt = createdAt;
    }

    public int getGoalId() {
        return goalId;
    }

    public int getLearnerId() {
        return learnerId;
    }

    public int getTargetLessons() {
        return targetLessons;
    }

    public int getTargetQuizzes() {
        return targetQuizzes;
    }

    public long getStartDate() {
        return startDate;
    }

    public long getEndDate() {
        return endDate;
    }

    public long getCreatedAt() {
        return createdAt;
    }
}
