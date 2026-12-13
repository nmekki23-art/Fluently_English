package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "placement_test_progress",
        foreignKeys = @ForeignKey(
                entity = Learner.class,
                parentColumns = "learnerId",
                childColumns = "learnerId",
                onDelete = ForeignKey.CASCADE
        )
)
public class PlacementTestProgress {

    @PrimaryKey
    private int learnerId;
    private int currentQuestion;
    private String answersJson;
    private long updatedAt;

    public PlacementTestProgress(int learnerId, int currentQuestion, String answersJson,
                                 long updatedAt) {
        this.learnerId = learnerId;
        this.currentQuestion = currentQuestion;
        this.answersJson = answersJson;
        this.updatedAt = updatedAt;
    }

    public int getLearnerId() {
        return learnerId;
    }

    public int getCurrentQuestion() {
        return currentQuestion;
    }

    public String getAnswersJson() {
        return answersJson;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }
}
