package com.miashs.fluentlyenglish;

import android.content.Context;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.LessonContentSeeder;
import com.miashs.fluentlyenglish.data.entity.Lesson;
import com.miashs.fluentlyenglish.data.entity.Vocabulary;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class LessonContentSeederTest {

    @Test
    public void seedsEveryLevelOnceWithStructuredArabicVocabulary() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        AppDatabase database = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).build();
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<?> result = executor.submit(() -> {
                LessonContentSeeder.seedIfNeeded(database);
                for (String level : new String[]{"A1", "A2", "B1", "B2"}) {
                    List<Lesson> lessons = database.lessonDao().getPublished(level, "en");
                    assertEquals(2, lessons.size());
                    for (Lesson lesson : lessons) {
                        JSONObject content = new JSONObject(lesson.getContent());
                        assertFalse(content.getString("explanation").isEmpty());
                        assertTrue(content.getJSONArray("examples").length() > 0);
                        List<Vocabulary> vocabulary =
                                database.vocabularyDao().getByLesson(lesson.getLessonId());
                        assertFalse(vocabulary.isEmpty());
                        assertNotNull(vocabulary.get(0).getTranslation());
                        assertFalse(vocabulary.get(0).getTranslation().isEmpty());
                    }
                }
                Lesson greetings = null;
                for (Lesson lesson : database.lessonDao().getPublished("A1", "en")) {
                    if ("Greetings and introductions".equals(lesson.getTitle())) {
                        greetings = lesson;
                        break;
                    }
                }
                assertNotNull(greetings);
                assertEquals("مرحبا", database.vocabularyDao()
                        .getByLesson(greetings.getLessonId()).get(0).getTranslation());

                LessonContentSeeder.seedIfNeeded(database);
                for (String level : new String[]{"A1", "A2", "B1", "B2"}) {
                    assertEquals(2, database.lessonDao().getPublished(level, "en").size());
                }
                return null;
            });
            result.get(30, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
            database.close();
        }
    }
}
