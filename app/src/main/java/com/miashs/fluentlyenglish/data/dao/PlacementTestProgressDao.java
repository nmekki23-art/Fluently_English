package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.miashs.fluentlyenglish.data.entity.PlacementTestProgress;

@Dao
public interface PlacementTestProgressDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void save(PlacementTestProgress progress);

    @Query("SELECT * FROM placement_test_progress WHERE learnerId = :learnerId LIMIT 1")
    PlacementTestProgress getByLearner(int learnerId);

    @Query("DELETE FROM placement_test_progress WHERE learnerId = :learnerId")
    void deleteByLearner(int learnerId);
}
