package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.miashs.fluentlyenglish.data.entity.Lesson;

import java.util.List;

@Dao
public interface LessonDao {

    @Insert
    long insert(Lesson lesson);

    @Update
    int update(Lesson lesson);

    @Delete
    int delete(Lesson lesson);

    @Query("SELECT * FROM lessons WHERE lessonId = :lessonId LIMIT 1")
    Lesson getById(int lessonId);

    @Query("SELECT * FROM lessons WHERE published = 1 "
            + "AND level = :level AND languageCode = :languageCode "
            + "ORDER BY createdAt DESC")
    List<Lesson> getPublished(String level, String languageCode);

    @Query("SELECT * FROM lessons WHERE createdByLearnerId = :teacherId "
            + "ORDER BY updatedAt DESC")
    List<Lesson> getCreatedBy(int teacherId);

    @Query("SELECT * FROM lessons ORDER BY published DESC, updatedAt DESC")
    List<Lesson> getAllForTeacher();

    @Query("SELECT * FROM lessons WHERE level = :level AND languageCode = :languageCode "
            + "ORDER BY createdAt DESC")
    List<Lesson> getByLevelAndLanguage(String level, String languageCode);
}
