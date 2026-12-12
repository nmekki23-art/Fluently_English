package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "lessons",
        foreignKeys = @ForeignKey(
                entity = Learner.class,
                parentColumns = "learnerId",
                childColumns = "createdByLearnerId",
                onDelete = ForeignKey.SET_NULL
        ),
        indices = {
                @Index(value = {"createdByLearnerId"}),
                @Index(value = {"level", "languageCode"})
        }
)
public class Lesson {

    @PrimaryKey(autoGenerate = true)
    private int lessonId;

    private Integer createdByLearnerId;
    private String level;
    private String languageCode;
    private String title;
    private String description;
    private String content;
    private boolean published;
    private long createdAt;
    private long updatedAt;

    public Lesson(int lessonId, Integer createdByLearnerId, String level,
                  String languageCode, String title, String description,
                  String content, boolean published, long createdAt, long updatedAt) {
        this.lessonId = lessonId;
        this.createdByLearnerId = createdByLearnerId;
        this.level = level;
        this.languageCode = languageCode;
        this.title = title;
        this.description = description;
        this.content = content;
        this.published = published;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public int getLessonId() {
        return lessonId;
    }

    public Integer getCreatedByLearnerId() {
        return createdByLearnerId;
    }

    public String getLevel() {
        return level;
    }

    public String getLanguageCode() {
        return languageCode;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getContent() {
        return content;
    }

    public boolean isPublished() {
        return published;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }
}
