package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.miashs.fluentlyenglish.data.entity.AdvancementTestAttempt;

import java.util.List;

@Dao
public interface AdvancementTestAttemptDao {

    @Insert
    long insert(AdvancementTestAttempt attempt);

    @Query("SELECT * FROM advancement_test_attempts "
            + "WHERE learnerId = :learnerId AND advancementTestId = :testId "
            + "ORDER BY attemptedAt DESC, id DESC")
    List<AdvancementTestAttempt> getForLearnerAndTest(int learnerId, int testId);

    @Query("SELECT COUNT(*) FROM advancement_test_attempts "
            + "WHERE learnerId = :learnerId AND advancementTestId = :testId "
            + "AND passed = 1")
    int countPassed(int learnerId, int testId);
}
