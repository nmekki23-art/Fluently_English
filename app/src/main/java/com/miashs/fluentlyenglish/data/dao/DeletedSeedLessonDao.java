package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.miashs.fluentlyenglish.data.entity.DeletedSeedLesson;

@Dao
public interface DeletedSeedLessonDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(DeletedSeedLesson lesson);

    @Query("SELECT EXISTS(SELECT 1 FROM deleted_seed_lessons "
            + "WHERE level = :level AND languageCode = :languageCode AND title = :title)")
    boolean wasDeleted(String level, String languageCode, String title);
}
