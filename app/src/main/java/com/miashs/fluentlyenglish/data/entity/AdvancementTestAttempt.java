package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "advancement_test_attempts",
        foreignKeys = {
                @ForeignKey(
                        entity = Learner.class,
                        parentColumns = "learnerId",
                        childColumns = "learnerId",
                        onDelete = ForeignKey.CASCADE
                ),
                @ForeignKey(
                        entity = AdvancementTest.class,
                        parentColumns = "id",
                        childColumns = "advancementTestId",
                        onDelete = ForeignKey.RESTRICT
                )
        },
        indices = {
                @Index("learnerId"),
                @Index("advancementTestId"),
                @Index(value = {"learnerId", "attemptedAt"})
        }
)
public class AdvancementTestAttempt {

    @PrimaryKey(autoGenerate = true)
    private int id;
    private int learnerId;
    private int advancementTestId;
    private int score;
    private int totalQuestions;
    private int correctAnswers;
    private boolean passed;
    private String answersJson;
    private long attemptedAt;

    public AdvancementTestAttempt(int id, int learnerId, int advancementTestId,
                                  int score, int totalQuestions, int correctAnswers,
                                  boolean passed, String answersJson, long attemptedAt) {
        this.id = id;
        this.learnerId = learnerId;
        this.advancementTestId = advancementTestId;
        this.score = score;
        this.totalQuestions = totalQuestions;
        this.correctAnswers = correctAnswers;
        this.passed = passed;
        this.answersJson = answersJson;
        this.attemptedAt = attemptedAt;
    }

    public int getId() { return id; }
    public int getLearnerId() { return learnerId; }
    public int getAdvancementTestId() { return advancementTestId; }
    public int getScore() { return score; }
    public int getTotalQuestions() { return totalQuestions; }
    public int getCorrectAnswers() { return correctAnswers; }
    public boolean isPassed() { return passed; }
    public String getAnswersJson() { return answersJson; }
    public long getAttemptedAt() { return attemptedAt; }
}
