package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.miashs.fluentlyenglish.data.entity.Quiz;

import java.util.List;

@Dao
public interface QuizDao {

    @Insert
    long insert(Quiz quiz);

    @Update
    int update(Quiz quiz);

    @Delete
    int delete(Quiz quiz);

    @Query("SELECT * FROM quizzes WHERE quizId = :quizId LIMIT 1")
    Quiz getById(int quizId);

    @Query("SELECT * FROM quizzes WHERE lessonId = :lessonId "
            + "AND languageCode = :languageCode ORDER BY quizId")
    List<Quiz> getByLesson(int lessonId, String languageCode);
}
