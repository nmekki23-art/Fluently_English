package com.miashs.fluentlyenglish;

import android.content.Context;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.entity.Learner;
import com.miashs.fluentlyenglish.data.entity.PlacementTestProgress;
import com.miashs.fluentlyenglish.data.entity.PlacementTestResult;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

@RunWith(AndroidJUnit4.class)
public class PlacementPersistenceTest {

    private AppDatabase database;
    private int learnerId;

    @Before
    public void setUp() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).build();
        learnerId = (int) database.learnerDao().insert(new Learner(
                0, "Test learner", 20, "A1", "placement-test@example.test",
                "hash", "salt", Learner.ROLE_LEARNER, "en", 1L));
    }

    @After
    public void tearDown() {
        database.close();
    }

    @Test
    public void savesPlacementProgressAndKeepsCompletedHistory() {
        PlacementTestProgress progress = new PlacementTestProgress(
                learnerId, 17, "[0,1,-1]", 2L);
        database.placementTestProgressDao().save(progress);
        assertEquals(17, database.placementTestProgressDao().getByLearner(learnerId)
                .getCurrentQuestion());

        PlacementTestResult result = new PlacementTestResult(0, learnerId, "A2",
                35, 60, "[0,1]", "{\"Grammar\":{\"correct\":8,\"total\":12}}", 3L);
        long resultId = database.placementTestResultDao().insert(result);
        PlacementTestResult saved = database.placementTestResultDao()
                .getById((int) resultId, learnerId);
        assertNotNull(saved);
        assertEquals("A2", saved.getLevel());
        assertEquals(35, saved.getCorrectCount());
        assertEquals(1, database.placementTestResultDao().getByLearner(learnerId).size());
        assertEquals((int) resultId, database.placementTestResultDao()
                .getLatestByLearner(learnerId).getResultId());
    }
}
