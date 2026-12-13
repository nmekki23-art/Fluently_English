package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.miashs.fluentlyenglish.data.entity.LearnerLevelHistory;

import java.util.List;

@Dao
public interface LearnerLevelHistoryDao {

    @Insert
    long insert(LearnerLevelHistory history);

    @Query("SELECT * FROM learner_level_history WHERE learnerId = :learnerId "
            + "ORDER BY changedAt DESC, id DESC")
    List<LearnerLevelHistory> getByLearner(int learnerId);
}
