package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.miashs.fluentlyenglish.data.entity.QuizQuestion;

import java.util.List;

@Dao
public interface QuizQuestionDao {

    @Insert
    long insert(QuizQuestion question);

    @Update
    int update(QuizQuestion question);

    @Delete
    int delete(QuizQuestion question);

    @Query("SELECT * FROM quiz_questions WHERE questionId = :questionId LIMIT 1")
    QuizQuestion getById(int questionId);

    @Query("SELECT * FROM quiz_questions WHERE quizId = :quizId ORDER BY position")
    List<QuizQuestion> getByQuiz(int quizId);
}
