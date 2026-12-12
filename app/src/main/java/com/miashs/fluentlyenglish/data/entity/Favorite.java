package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "favorites",
        foreignKeys = {
                @ForeignKey(
                        entity = Learner.class,
                        parentColumns = "learnerId",
                        childColumns = "learnerId",
                        onDelete = ForeignKey.CASCADE
                ),
                @ForeignKey(
                        entity = Vocabulary.class,
                        parentColumns = "vocabularyId",
                        childColumns = "vocabularyId",
                        onDelete = ForeignKey.CASCADE
                )
        },
        indices = {
                @Index(value = {"learnerId"}),
                @Index(value = {"vocabularyId"}),
                @Index(value = {"learnerId", "vocabularyId"}, unique = true)
        }
)
public class Favorite {

    @PrimaryKey(autoGenerate = true)
    private int favoriteId;

    private int learnerId;
    private int vocabularyId;
    private long createdAt;

    public Favorite(int favoriteId, int learnerId, int vocabularyId, long createdAt) {
        this.favoriteId = favoriteId;
        this.learnerId = learnerId;
        this.vocabularyId = vocabularyId;
        this.createdAt = createdAt;
    }

    public int getFavoriteId() {
        return favoriteId;
    }

    public int getLearnerId() {
        return learnerId;
    }

    public int getVocabularyId() {
        return vocabularyId;
    }

    public long getCreatedAt() {
        return createdAt;
    }
}
