package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "exercise_attempts",
        foreignKeys = {
                @ForeignKey(
                        entity = Learner.class,
                        parentColumns = "learnerId",
                        childColumns = "learnerId",
                        onDelete = ForeignKey.CASCADE
                ),
                @ForeignKey(
                        entity = Exercise.class,
                        parentColumns = "exerciseId",
                        childColumns = "exerciseId",
                        onDelete = ForeignKey.CASCADE
                )
        },
        indices = {
                @Index(value = {"learnerId"}),
                @Index(value = {"exerciseId"}),
                @Index(value = {"learnerId", "exerciseId"}, unique = true)
        }
)
public class ExerciseAttempt {

    @PrimaryKey(autoGenerate = true)
    private int attemptId;

    private int learnerId;
    private int exerciseId;
    private boolean correct;
    private long completedAt;

    public ExerciseAttempt(int attemptId, int learnerId, int exerciseId,
                           boolean correct, long completedAt) {
        this.attemptId = attemptId;
        this.learnerId = learnerId;
        this.exerciseId = exerciseId;
        this.correct = correct;
        this.completedAt = completedAt;
    }

    public int getAttemptId() {
        return attemptId;
    }

    public int getLearnerId() {
        return learnerId;
    }

    public int getExerciseId() {
        return exerciseId;
    }

    public boolean isCorrect() {
        return correct;
    }

    public long getCompletedAt() {
        return completedAt;
    }
}
