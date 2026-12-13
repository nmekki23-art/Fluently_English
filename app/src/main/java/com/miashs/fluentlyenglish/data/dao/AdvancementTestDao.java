package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.miashs.fluentlyenglish.data.entity.AdvancementTest;

import java.util.List;

@Dao
public interface AdvancementTestDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insert(AdvancementTest test);

    @Query("SELECT * FROM advancement_tests WHERE sourceLevel = :level LIMIT 1")
    AdvancementTest getForLevel(String level);

    @Query("SELECT * FROM advancement_tests ORDER BY sourceLevel")
    List<AdvancementTest> getAll();
}
