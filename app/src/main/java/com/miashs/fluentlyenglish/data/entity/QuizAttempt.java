package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "quiz_attempts",
        foreignKeys = {
                @ForeignKey(
                        entity = Learner.class,
                        parentColumns = "learnerId",
                        childColumns = "learnerId",
                        onDelete = ForeignKey.CASCADE
                ),
                @ForeignKey(
                        entity = Quiz.class,
                        parentColumns = "quizId",
                        childColumns = "quizId",
                        onDelete = ForeignKey.CASCADE
                )
        },
        indices = {
                @Index(value = {"learnerId"}),
                @Index(value = {"quizId"}),
                @Index(value = {"learnerId", "completedAt"})
        }
)
public class QuizAttempt {

    @PrimaryKey(autoGenerate = true)
    private int attemptId;

    private int learnerId;
    private int quizId;
    private int score;
    private int totalQuestions;
    private int correctAnswers;
    private long completedAt;

    public QuizAttempt(int attemptId, int learnerId, int quizId, int score,
                       int totalQuestions, int correctAnswers, long completedAt) {
        this.attemptId = attemptId;
        this.learnerId = learnerId;
        this.quizId = quizId;
        this.score = score;
        this.totalQuestions = totalQuestions;
        this.correctAnswers = correctAnswers;
        this.completedAt = completedAt;
    }

    public int getAttemptId() {
        return attemptId;
    }

    public int getLearnerId() {
        return learnerId;
    }

    public int getQuizId() {
        return quizId;
    }

    public int getScore() {
        return score;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public int getCorrectAnswers() {
        return correctAnswers;
    }

    public long getCompletedAt() {
        return completedAt;
    }
}
