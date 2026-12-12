package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "exercises",
        foreignKeys = @ForeignKey(
                entity = Lesson.class,
                parentColumns = "lessonId",
                childColumns = "lessonId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index(value = {"lessonId", "position"})}
)
public class Exercise {

    @PrimaryKey(autoGenerate = true)
    private int exerciseId;

    private int lessonId;
    private String languageCode;
    private String exerciseType;
    private String prompt;
    private String optionsJson;
    private String correctAnswer;
    private String explanation;
    private int position;

    public Exercise(int exerciseId, int lessonId, String languageCode,
                    String exerciseType, String prompt, String optionsJson,
                    String correctAnswer, String explanation, int position) {
        this.exerciseId = exerciseId;
        this.lessonId = lessonId;
        this.languageCode = languageCode;
        this.exerciseType = exerciseType;
        this.prompt = prompt;
        this.optionsJson = optionsJson;
        this.correctAnswer = correctAnswer;
        this.explanation = explanation;
        this.position = position;
    }

    public int getExerciseId() {
        return exerciseId;
    }

    public int getLessonId() {
        return lessonId;
    }

    public String getLanguageCode() {
        return languageCode;
    }

    public String getExerciseType() {
        return exerciseType;
    }

    public String getPrompt() {
        return prompt;
    }

    public String getOptionsJson() {
        return optionsJson;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public String getExplanation() {
        return explanation;
    }

    public int getPosition() {
        return position;
    }
}
