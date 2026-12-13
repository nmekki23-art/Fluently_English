package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.miashs.fluentlyenglish.data.entity.LearnerPerformanceHistory;

import java.util.List;

@Dao
public interface LearnerPerformanceHistoryDao {

    @Insert
    long insert(LearnerPerformanceHistory history);

    @Query("SELECT * FROM learner_performance_history WHERE learnerId = :learnerId "
            + "ORDER BY createdAt DESC, id DESC LIMIT :limit")
    List<LearnerPerformanceHistory> getRecent(int learnerId, int limit);

    @Query("SELECT * FROM learner_performance_history WHERE learnerId = :learnerId "
            + "AND level = :level ORDER BY createdAt DESC, id DESC LIMIT :limit")
    List<LearnerPerformanceHistory> getRecentForLevel(int learnerId, String level, int limit);

    @Query("SELECT * FROM learner_performance_history WHERE learnerId = :learnerId "
            + "AND level = :level ORDER BY createdAt DESC, id DESC")
    List<LearnerPerformanceHistory> getForLearnerAndLevel(int learnerId, String level);
}
