package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "quiz_questions",
        foreignKeys = @ForeignKey(
                entity = Quiz.class,
                parentColumns = "quizId",
                childColumns = "quizId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index(value = {"quizId", "position"}, unique = true)}
)
public class QuizQuestion {

    @PrimaryKey(autoGenerate = true)
    private int questionId;

    private int quizId;
    private String prompt;
    private String optionsJson;
    private int correctAnswerIndex;
    private String explanation;
    private int position;

    public QuizQuestion(int questionId, int quizId, String prompt, String optionsJson,
                        int correctAnswerIndex, String explanation, int position) {
        this.questionId = questionId;
        this.quizId = quizId;
        this.prompt = prompt;
        this.optionsJson = optionsJson;
        this.correctAnswerIndex = correctAnswerIndex;
        this.explanation = explanation;
        this.position = position;
    }

    public int getQuestionId() {
        return questionId;
    }

    public int getQuizId() {
        return quizId;
    }

    public String getPrompt() {
        return prompt;
    }

    public String getOptionsJson() {
        return optionsJson;
    }

    public int getCorrectAnswerIndex() {
        return correctAnswerIndex;
    }

    public String getExplanation() {
        return explanation;
    }

    public int getPosition() {
        return position;
    }
}
