package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.miashs.fluentlyenglish.data.entity.Exercise;

import java.util.List;

@Dao
public interface ExerciseDao {

    @Insert
    long insert(Exercise exercise);

    @Update
    int update(Exercise exercise);

    @Delete
    int delete(Exercise exercise);

    @Query("SELECT * FROM exercises WHERE exerciseId = :exerciseId LIMIT 1")
    Exercise getById(int exerciseId);

    @Query("SELECT * FROM exercises WHERE lessonId = :lessonId ORDER BY position")
    List<Exercise> getByLesson(int lessonId);
}
