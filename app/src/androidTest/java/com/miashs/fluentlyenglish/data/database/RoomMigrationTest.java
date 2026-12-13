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
