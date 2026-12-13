package com.miashs.fluentlyenglish.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.miashs.fluentlyenglish.data.entity.Vocabulary;

import java.util.List;

@Dao
public interface VocabularyDao {

    @Insert
    long insert(Vocabulary vocabulary);

    @Update
    int update(Vocabulary vocabulary);

    @Delete
    int delete(Vocabulary vocabulary);

    @Query("SELECT * FROM vocabulary WHERE vocabularyId = :vocabularyId LIMIT 1")
    Vocabulary getById(int vocabularyId);

    @Query("SELECT * FROM vocabulary WHERE lessonId = :lessonId "
            + "ORDER BY word COLLATE NOCASE")
    List<Vocabulary> getByLesson(int lessonId);

    @Query("DELETE FROM vocabulary WHERE lessonId = :lessonId")
    int deleteByLesson(int lessonId);
}
