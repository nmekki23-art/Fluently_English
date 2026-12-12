package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import com.miashs.fluentlyenglish.data.entity.QuizAttempt;

import java.util.List;

@Dao
public interface QuizAttemptDao {

    @Insert
    long insert(QuizAttempt attempt);

    @Delete
    int delete(QuizAttempt attempt);

    @Query("SELECT * FROM quiz_attempts WHERE attemptId = :attemptId LIMIT 1")
    QuizAttempt getById(int attemptId);

    @Query("SELECT * FROM quiz_attempts WHERE learnerId = :learnerId "
            + "ORDER BY completedAt DESC")
    List<QuizAttempt> getByLearner(int learnerId);

    @Query("SELECT * FROM quiz_attempts WHERE learnerId = :learnerId "
            + "AND quizId = :quizId ORDER BY completedAt DESC")
    List<QuizAttempt> getByLearnerAndQuiz(int learnerId, int quizId);
}
