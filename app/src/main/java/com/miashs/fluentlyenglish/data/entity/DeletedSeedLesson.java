package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.annotation.NonNull;

@Entity(
        tableName = "deleted_seed_lessons",
        primaryKeys = {"level", "languageCode", "title"}
)
public class DeletedSeedLesson {

    @NonNull
    private String level;
    @NonNull
    private String languageCode;
    @NonNull
    private String title;
    private long deletedAt;

    public DeletedSeedLesson(String level, String languageCode, String title, long deletedAt) {
        this.level = level;
        this.languageCode = languageCode;
        this.title = title;
        this.deletedAt = deletedAt;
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

    public long getDeletedAt() {
        return deletedAt;
    }
}
