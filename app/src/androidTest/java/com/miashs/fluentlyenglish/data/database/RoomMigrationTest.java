package com.miashs.fluentlyenglish.data.database;

import android.content.Context;
import android.database.Cursor;

import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class RoomMigrationTest {

    @Test
    public void migrationFromFourToFivePreservesLearnersAndAddsPlacementTables() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String databaseName = "migration-test-" + System.currentTimeMillis();
        SupportSQLiteOpenHelper helper = new FrameworkSQLiteOpenHelperFactory().create(
                SupportSQLiteOpenHelper.Configuration.builder(context)
                        .name(databaseName)
                        .callback(new SupportSQLiteOpenHelper.Callback(4) {
                            @Override
                            public void onCreate(SupportSQLiteDatabase database) {
                                database.execSQL("CREATE TABLE `learners` ("
                                        + "`learnerId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                                        + "`name` TEXT NOT NULL, `age` INTEGER NOT NULL, "
                                        + "`level` TEXT NOT NULL, `email` TEXT NOT NULL, "
                                        + "`passwordHash` TEXT NOT NULL, "
                                        + "`passwordSalt` TEXT NOT NULL, `role` TEXT NOT NULL, "
                                        + "`preferredLanguage` TEXT NOT NULL, "
                                        + "`createdAt` INTEGER NOT NULL)");
                                database.execSQL("INSERT INTO `learners` VALUES "
                                        + "(1, 'Existing Learner', 25, 'B2', "
                                        + "'existing@example.com', 'hash', 'salt', "
                                        + "'LEARNER', 'en', 1)");
                            }

                            @Test
                            public void migrationFromFiveToSixPreservesLearnerAndBackfillsLevelProgress() {
                                Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
                                String databaseName = "progress-migration-test-" + System.currentTimeMillis();
                                SupportSQLiteOpenHelper helper = new FrameworkSQLiteOpenHelperFactory().create(
                                        SupportSQLiteOpenHelper.Configuration.builder(context)
                                                .name(databaseName)
                                                .callback(new SupportSQLiteOpenHelper.Callback(5) {
                                                    @Override
                                                    public void onCreate(SupportSQLiteDatabase database) {
                                                        database.execSQL("CREATE TABLE `learners` ("
                                                                + "`learnerId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                                                                + "`name` TEXT NOT NULL, `age` INTEGER NOT NULL, "
                                                                + "`level` TEXT NOT NULL, `email` TEXT NOT NULL, "
                                                                + "`passwordHash` TEXT NOT NULL, "
                                                                + "`passwordSalt` TEXT NOT NULL, `role` TEXT NOT NULL, "
                                                                + "`preferredLanguage` TEXT NOT NULL, "
                                                                + "`createdAt` INTEGER NOT NULL)");
                                                        database.execSQL("CREATE TABLE `lessons` ("
                                                                + "`lessonId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                                                                + "`createdByLearnerId` INTEGER, `level` TEXT NOT NULL, "
                                                                + "`languageCode` TEXT NOT NULL, `title` TEXT NOT NULL, "
                                                                + "`description` TEXT NOT NULL, `content` TEXT NOT NULL, "
                                                                + "`published` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, "
                                                                + "`updatedAt` INTEGER NOT NULL)");
                                                        database.execSQL("CREATE TABLE `lesson_progress` ("
                                                                + "`progressId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                                                                + "`learnerId` INTEGER NOT NULL, `lessonId` INTEGER NOT NULL, "
                                                                + "`completed` INTEGER NOT NULL, `lastViewedAt` INTEGER NOT NULL, "
                                                                + "`completedAt` INTEGER)");
                                                        database.execSQL("INSERT INTO `learners` VALUES "
                                                                + "(1, 'Existing Learner', 25, 'B1', "
                                                                + "'existing@example.com', 'hash', 'salt', "
                                                                + "'LEARNER', 'en', 10)");
                                                        database.execSQL("INSERT INTO `lessons` VALUES "
                                                                + "(1, NULL, 'B1', 'en', 'Completed lesson', '', '', 1, 1, 1), "
                                                                + "(2, NULL, 'B1', 'en', 'Unfinished lesson', '', '', 1, 2, 2)");
                                                        database.execSQL("INSERT INTO `lesson_progress` VALUES "
                                                                + "(1, 1, 1, 1, 100, 100)");
                                                    }

                                                    @Override
                                                    public void onUpgrade(SupportSQLiteDatabase database,
                                                                          int oldVersion, int newVersion) {
                                                        throw new AssertionError("Unexpected implicit migration.");
                                                    }
                                                })
                                                .build());
                                try {
                                    SupportSQLiteDatabase database = helper.getWritableDatabase();
                                    AppDatabase.MIGRATION_5_6.migrate(database);

                                    Cursor learner = database.query(
                                            "SELECT email, level FROM learners WHERE learnerId = 1");
                                    try {
                                        assertTrue(learner.moveToFirst());
                                        assertEquals("existing@example.com", learner.getString(0));
                                        assertEquals("B1", learner.getString(1));
                                    } finally {
                                        learner.close();
                                    }
                                    Cursor progress = database.query(
                                            "SELECT totalRequiredLessons, completedLessons, completionPercentage, "
                                                    + "advancementTestUnlocked FROM learner_level_progress "
                                                    + "WHERE learnerId = 1 AND level = 'B1'");
                                    try {
                                        assertTrue(progress.moveToFirst());
                                        assertEquals(2, progress.getInt(0));
                                        assertEquals(1, progress.getInt(1));
                                        assertEquals(50, progress.getInt(2));
                                        assertEquals(0, progress.getInt(3));
                                    } finally {
                                        progress.close();
                                    }
                                    assertTableExists(database, "learner_level_history");
                                    assertTableExists(database, "advancement_test_attempts");
                                    Cursor tests = database.query("SELECT COUNT(*) FROM advancement_tests");
                                    try {
                                        assertTrue(tests.moveToFirst());
                                        assertEquals(4, tests.getInt(0));
                                    } finally {
                                        tests.close();
                                    }
                                } finally {
                                    helper.close();
                                    context.deleteDatabase(databaseName);
                                }
                            }

                            @Override
                            public void onUpgrade(SupportSQLiteDatabase database,
                                                  int oldVersion, int newVersion) {
                                throw new AssertionError("Unexpected implicit migration.");
                            }
                        })
                        .build());
        try {
            SupportSQLiteDatabase database = helper.getWritableDatabase();
            AppDatabase.MIGRATION_4_5.migrate(database);

            Cursor learner = database.query(
                    "SELECT email, level FROM learners WHERE learnerId = 1");
            try {
                assertTrue(learner.moveToFirst());
                assertEquals("existing@example.com", learner.getString(0));
                assertEquals("B2", learner.getString(1));
            } finally {
                learner.close();
            }
            assertTableExists(database, "placement_test_results");
            assertTableExists(database, "placement_test_progress");
        } finally {
            helper.close();
            context.deleteDatabase(databaseName);
        }
    }

    private static void assertTableExists(SupportSQLiteDatabase database, String tableName) {
        Cursor table = database.query(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?",
                new Object[]{tableName});
        try {
            assertTrue(table.moveToFirst());
        } finally {
            table.close();
        }
    }
}
