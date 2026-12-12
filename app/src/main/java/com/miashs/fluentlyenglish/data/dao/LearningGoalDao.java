package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.miashs.fluentlyenglish.data.entity.LearningGoal;

import java.util.List;

@Dao
public interface LearningGoalDao {

    @Insert
    long insert(LearningGoal goal);

    @Update
    int update(LearningGoal goal);

    @Delete
    int delete(LearningGoal goal);

    @Query("SELECT * FROM learning_goals WHERE goalId = :goalId LIMIT 1")
    LearningGoal getById(int goalId);

    @Query("SELECT * FROM learning_goals WHERE learnerId = :learnerId "
            + "ORDER BY startDate DESC")
    List<LearningGoal> getByLearner(int learnerId);

    @Query("SELECT * FROM learning_goals WHERE learnerId = :learnerId "
            + "AND startDate <= :time AND endDate >= :time ORDER BY startDate DESC")
    List<LearningGoal> getActiveByLearner(int learnerId, long time);
}
