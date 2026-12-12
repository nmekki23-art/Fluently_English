package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "vocabulary",
        foreignKeys = @ForeignKey(
                entity = Lesson.class,
                parentColumns = "lessonId",
                childColumns = "lessonId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {
                @Index(value = {"lessonId"}),
                @Index(value = {"lessonId", "word", "languageCode"}, unique = true)
        }
)
public class Vocabulary {

    @PrimaryKey(autoGenerate = true)
    private int vocabularyId;

    private int lessonId;
    private String word;
    private String translation;
    private String languageCode;
    private String pronunciation;
    private String example;

    public Vocabulary(int vocabularyId, int lessonId, String word, String translation,
                      String languageCode, String pronunciation, String example) {
        this.vocabularyId = vocabularyId;
        this.lessonId = lessonId;
        this.word = word;
        this.translation = translation;
        this.languageCode = languageCode;
        this.pronunciation = pronunciation;
        this.example = example;
    }

    public int getVocabularyId() {
        return vocabularyId;
    }

    public int getLessonId() {
        return lessonId;
    }

    public String getWord() {
        return word;
    }

    public String getTranslation() {
        return translation;
    }

    public String getLanguageCode() {
        return languageCode;
    }

    public String getPronunciation() {
        return pronunciation;
    }

    public String getExample() {
        return example;
    }
}
