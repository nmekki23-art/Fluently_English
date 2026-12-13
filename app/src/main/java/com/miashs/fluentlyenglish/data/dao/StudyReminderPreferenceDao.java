package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.miashs.fluentlyenglish.data.entity.StudyReminderPreference;

@Dao
public interface StudyReminderPreferenceDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void save(StudyReminderPreference preference);

    @Query("SELECT * FROM study_reminder_preferences WHERE learnerId = :learnerId LIMIT 1")
    StudyReminderPreference getByLearner(int learnerId);
}
