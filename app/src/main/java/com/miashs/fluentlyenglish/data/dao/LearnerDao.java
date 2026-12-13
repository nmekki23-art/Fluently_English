package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.miashs.fluentlyenglish.data.entity.Learner;

import java.util.List;

@Dao
public interface LearnerDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insert(Learner learner);

    @Update
    int update(Learner learner);

    @Delete
    int delete(Learner learner);

    @Query("SELECT * FROM learners WHERE learnerId = :learnerId LIMIT 1")
    Learner getById(int learnerId);

    @Query("SELECT * FROM learners WHERE email = :email LIMIT 1")
    Learner getByEmail(String email);

    @Query("SELECT * FROM learners WHERE role = :role ORDER BY name COLLATE NOCASE")
    List<Learner> getByRole(String role);

    @Query("SELECT COUNT(*) FROM learners WHERE role = :role")
    int countByRole(String role);
}
