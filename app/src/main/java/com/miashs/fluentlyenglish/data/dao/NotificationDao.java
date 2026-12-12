package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.miashs.fluentlyenglish.data.entity.Notification;

import java.util.List;

@Dao
public interface NotificationDao {

    @Insert
    long insert(Notification notification);

    @Update
    int update(Notification notification);

    @Delete
    int delete(Notification notification);

    @Query("SELECT * FROM study_notifications WHERE learnerId = :learnerId "
            + "ORDER BY scheduledAt DESC")
    List<Notification> getByLearner(int learnerId);

    @Query("SELECT * FROM study_notifications WHERE scheduledAt <= :time "
            + "AND deliveredAt IS NULL ORDER BY scheduledAt")
    List<Notification> getDue(long time);
}
