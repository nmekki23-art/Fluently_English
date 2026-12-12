package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "quizzes",
        foreignKeys = @ForeignKey(
                entity = Lesson.class,
                parentColumns = "lessonId",
                childColumns = "lessonId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index(value = {"lessonId", "languageCode"})}
)
public class Quiz {

    @PrimaryKey(autoGenerate = true)
    private int quizId;

    private int lessonId;
    private String languageCode;
    private String title;
    private int passingScore;

    public Quiz(int quizId, int lessonId, String languageCode, String title,
                int passingScore) {
        this.quizId = quizId;
        this.lessonId = lessonId;
        this.languageCode = languageCode;
        this.title = title;
        this.passingScore = passingScore;
    }

    public int getQuizId() {
        return quizId;
    }

    public int getLessonId() {
        return lessonId;
    }

    public String getLanguageCode() {
        return languageCode;
    }

    public String getTitle() {
        return title;
    }

    public int getPassingScore() {
        return passingScore;
    }
}
