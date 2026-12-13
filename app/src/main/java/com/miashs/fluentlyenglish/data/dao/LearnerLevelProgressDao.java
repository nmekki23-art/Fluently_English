package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.miashs.fluentlyenglish.data.entity.LearnerLevelProgress;

import java.util.List;

@Dao
public interface LearnerLevelProgressDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insertIfMissing(LearnerLevelProgress progress);

    @Update
    int update(LearnerLevelProgress progress);

    @Query("SELECT * FROM learner_level_progress "
            + "WHERE learnerId = :learnerId AND level = :level LIMIT 1")
    LearnerLevelProgress getForLearnerAndLevel(int learnerId, String level);

    @Query("SELECT * FROM learner_level_progress WHERE learnerId = :learnerId "
            + "ORDER BY startedAt")
    List<LearnerLevelProgress> getByLearner(int learnerId);
}
