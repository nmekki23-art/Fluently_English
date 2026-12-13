package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.miashs.fluentlyenglish.data.entity.AdvancementTestQuestion;

import java.util.List;

@Dao
public interface AdvancementTestQuestionDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insert(AdvancementTestQuestion question);

    @Query("SELECT * FROM advancement_test_questions "
            + "WHERE advancementTestId = :testId ORDER BY position")
    List<AdvancementTestQuestion> getForTest(int testId);
}
