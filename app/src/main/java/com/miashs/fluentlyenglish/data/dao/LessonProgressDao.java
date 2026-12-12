package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.miashs.fluentlyenglish.data.entity.LessonProgress;

import java.util.List;

@Dao
public interface LessonProgressDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long save(LessonProgress progress);

    @Update
    int update(LessonProgress progress);

    @Query("SELECT * FROM lesson_progress WHERE learnerId = :learnerId "
            + "AND lessonId = :lessonId LIMIT 1")
    LessonProgress getForLesson(int learnerId, int lessonId);

    @Query("SELECT * FROM lesson_progress WHERE learnerId = :learnerId "
            + "ORDER BY lastViewedAt DESC")
    List<LessonProgress> getByLearner(int learnerId);

    @Query("SELECT COUNT(*) FROM lesson_progress WHERE learnerId = :learnerId "
            + "AND completed = 1")
    int countCompletedByLearner(int learnerId);
}
