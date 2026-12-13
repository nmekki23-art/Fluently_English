package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.miashs.fluentlyenglish.data.entity.Favorite;

import java.util.List;

@Dao
public interface FavoriteDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insert(Favorite favorite);

    @Delete
    int delete(Favorite favorite);

    @Query("DELETE FROM favorites WHERE learnerId = :learnerId "
            + "AND vocabularyId = :vocabularyId")
    int remove(int learnerId, int vocabularyId);

    @Query("SELECT * FROM favorites WHERE learnerId = :learnerId "
            + "ORDER BY createdAt DESC")
    List<Favorite> getByLearner(int learnerId);

    @Query("SELECT vocabularyId FROM favorites WHERE learnerId = :learnerId "
            + "AND vocabularyId IN (:vocabularyIds)")
    List<Integer> getVocabularyIdsByLearner(int learnerId, List<Integer> vocabularyIds);

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE learnerId = :learnerId "
            + "AND vocabularyId = :vocabularyId)")
    boolean isFavorite(int learnerId, int vocabularyId);
}
