package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.miashs.fluentlyenglish.data.entity.PlacementTestResult;

import java.util.List;

@Dao
public interface PlacementTestResultDao {

    @Insert
    long insert(PlacementTestResult result);

    @Query("SELECT * FROM placement_test_results WHERE learnerId = :learnerId "
            + "ORDER BY completedAt DESC, resultId DESC")
    List<PlacementTestResult> getByLearner(int learnerId);

    @Query("SELECT * FROM placement_test_results WHERE learnerId = :learnerId "
            + "ORDER BY completedAt DESC, resultId DESC LIMIT 1")
    PlacementTestResult getLatestByLearner(int learnerId);

    @Query("SELECT * FROM placement_test_results WHERE resultId = :resultId "
            + "AND learnerId = :learnerId LIMIT 1")
    PlacementTestResult getById(int resultId, int learnerId);
}
