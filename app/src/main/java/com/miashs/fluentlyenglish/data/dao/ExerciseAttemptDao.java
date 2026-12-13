package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.miashs.fluentlyenglish.data.entity.ExerciseAttempt;

import java.util.List;

@Dao
public interface ExerciseAttemptDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long save(ExerciseAttempt attempt);

    @Query("SELECT * FROM exercise_attempts WHERE learnerId = :learnerId "
            + "AND exerciseId = :exerciseId LIMIT 1")
    ExerciseAttempt getForExercise(int learnerId, int exerciseId);

    @Query("SELECT * FROM exercise_attempts WHERE learnerId = :learnerId "
            + "ORDER BY completedAt DESC")
    List<ExerciseAttempt> getByLearner(int learnerId);

    @Query("SELECT * FROM exercise_attempts WHERE learnerId = :learnerId "
            + "AND exerciseId IN (:exerciseIds)")
    List<ExerciseAttempt> getForExercises(int learnerId, List<Integer> exerciseIds);
}
