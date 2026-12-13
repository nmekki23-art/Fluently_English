package com.miashs.fluentlyenglish.data.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.RoomDatabase;
import androidx.room.Room;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.miashs.fluentlyenglish.data.dao.ExerciseDao;
import com.miashs.fluentlyenglish.data.dao.ExerciseAttemptDao;
import com.miashs.fluentlyenglish.data.dao.DeletedSeedLessonDao;
import com.miashs.fluentlyenglish.data.dao.AdvancementTestAttemptDao;
import com.miashs.fluentlyenglish.data.dao.AdvancementTestDao;
import com.miashs.fluentlyenglish.data.dao.AdvancementTestQuestionDao;
import com.miashs.fluentlyenglish.data.dao.FavoriteDao;
import com.miashs.fluentlyenglish.data.dao.LearnerDao;
import com.miashs.fluentlyenglish.data.dao.LearnerLevelHistoryDao;
import com.miashs.fluentlyenglish.data.dao.LearnerLevelProgressDao;
import com.miashs.fluentlyenglish.data.dao.LearnerPerformanceHistoryDao;
import com.miashs.fluentlyenglish.data.dao.LearningGoalDao;
import com.miashs.fluentlyenglish.data.dao.LessonDao;
import com.miashs.fluentlyenglish.data.dao.LessonProgressDao;
import com.miashs.fluentlyenglish.data.dao.NotificationDao;
import com.miashs.fluentlyenglish.data.dao.StudyReminderPreferenceDao;
import com.miashs.fluentlyenglish.data.dao.QuizAttemptDao;
import com.miashs.fluentlyenglish.data.dao.QuizDao;
import com.miashs.fluentlyenglish.data.dao.QuizQuestionDao;
import com.miashs.fluentlyenglish.data.dao.VocabularyDao;
import com.miashs.fluentlyenglish.data.dao.PlacementTestResultDao;
import com.miashs.fluentlyenglish.data.dao.PlacementTestProgressDao;
import com.miashs.fluentlyenglish.data.entity.Exercise;
import com.miashs.fluentlyenglish.data.entity.ExerciseAttempt;
import com.miashs.fluentlyenglish.data.entity.DeletedSeedLesson;
import com.miashs.fluentlyenglish.data.entity.AdvancementTest;
import com.miashs.fluentlyenglish.data.entity.AdvancementTestAttempt;
import com.miashs.fluentlyenglish.data.entity.AdvancementTestQuestion;
import com.miashs.fluentlyenglish.data.entity.Favorite;
import com.miashs.fluentlyenglish.data.entity.Learner;
import com.miashs.fluentlyenglish.data.entity.LearnerLevelHistory;
import com.miashs.fluentlyenglish.data.entity.LearnerLevelProgress;
import com.miashs.fluentlyenglish.data.entity.LearnerPerformanceHistory;
import com.miashs.fluentlyenglish.data.entity.LearningGoal;
import com.miashs.fluentlyenglish.data.entity.Lesson;
import com.miashs.fluentlyenglish.data.entity.LessonProgress;
import com.miashs.fluentlyenglish.data.entity.Notification;
import com.miashs.fluentlyenglish.data.entity.StudyReminderPreference;
import com.miashs.fluentlyenglish.data.entity.Quiz;
import com.miashs.fluentlyenglish.data.entity.QuizAttempt;
import com.miashs.fluentlyenglish.data.entity.QuizQuestion;
import com.miashs.fluentlyenglish.data.entity.Vocabulary;
import com.miashs.fluentlyenglish.data.entity.PlacementTestResult;
import com.miashs.fluentlyenglish.data.entity.PlacementTestProgress;

@Database(
        entities = {
                Learner.class,
                Lesson.class,
                Vocabulary.class,
                Exercise.class,
                ExerciseAttempt.class,
                Quiz.class,
                QuizQuestion.class,
                QuizAttempt.class,
                Favorite.class,
                LessonProgress.class,
                Notification.class,
                LearningGoal.class,
                StudyReminderPreference.class,
                DeletedSeedLesson.class,
                PlacementTestResult.class,
                PlacementTestProgress.class,
                LearnerLevelHistory.class,
                LearnerLevelProgress.class,
                AdvancementTest.class,
                AdvancementTestAttempt.class,
                AdvancementTestQuestion.class,
                LearnerPerformanceHistory.class
        },
        version = 6,
        exportSchema = true
)
public abstract class AppDatabase extends RoomDatabase {

    private static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `exercise_attempts` ("
                    + "`attemptId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`learnerId` INTEGER NOT NULL, "
                    + "`exerciseId` INTEGER NOT NULL, "
                    + "`correct` INTEGER NOT NULL, "
                    + "`completedAt` INTEGER NOT NULL, "
                    + "FOREIGN KEY(`learnerId`) REFERENCES `learners`(`learnerId`) "
                    + "ON UPDATE NO ACTION ON DELETE CASCADE, "
                    + "FOREIGN KEY(`exerciseId`) REFERENCES `exercises`(`exerciseId`) "
                    + "ON UPDATE NO ACTION ON DELETE CASCADE)");
            database.execSQL("CREATE INDEX IF NOT EXISTS "
                    + "`index_exercise_attempts_learnerId` "
                    + "ON `exercise_attempts` (`learnerId`)");
            database.execSQL("CREATE INDEX IF NOT EXISTS "
                    + "`index_exercise_attempts_exerciseId` "
                    + "ON `exercise_attempts` (`exerciseId`)");
            database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS "
                    + "`index_exercise_attempts_learnerId_exerciseId` "
                    + "ON `exercise_attempts` (`learnerId`, `exerciseId`)");
        }
    };

    private static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `study_reminder_preferences` ("
                    + "`learnerId` INTEGER NOT NULL, "
                    + "`enabled` INTEGER NOT NULL, "
                    + "`hour` INTEGER NOT NULL, "
                    + "`minute` INTEGER NOT NULL, "
                    + "`studyDaysMask` INTEGER NOT NULL, "
                    + "`updatedAt` INTEGER NOT NULL, "
                    + "PRIMARY KEY(`learnerId`), "
                    + "FOREIGN KEY(`learnerId`) REFERENCES `learners`(`learnerId`) "
                    + "ON UPDATE NO ACTION ON DELETE CASCADE)");
        }
    };

    private static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `deleted_seed_lessons` ("
                    + "`level` TEXT NOT NULL, "
                    + "`languageCode` TEXT NOT NULL, "
                    + "`title` TEXT NOT NULL, "
                    + "`deletedAt` INTEGER NOT NULL, "
                    + "PRIMARY KEY(`level`, `languageCode`, `title`))");
        }
    };

    static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `placement_test_results` ("
                    + "`resultId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`learnerId` INTEGER NOT NULL, "
                    + "`level` TEXT, "
                    + "`correctCount` INTEGER NOT NULL, "
                    + "`totalCount` INTEGER NOT NULL, "
                    + "`answersJson` TEXT, "
                    + "`skillScoresJson` TEXT, "
                    + "`completedAt` INTEGER NOT NULL, "
                    + "FOREIGN KEY(`learnerId`) REFERENCES `learners`(`learnerId`) "
                    + "ON UPDATE NO ACTION ON DELETE CASCADE)");
            database.execSQL("CREATE INDEX IF NOT EXISTS "
                    + "`index_placement_test_results_learnerId_completedAt` "
                    + "ON `placement_test_results` (`learnerId`, `completedAt`)");
            database.execSQL("CREATE TABLE IF NOT EXISTS `placement_test_progress` ("
                    + "`learnerId` INTEGER NOT NULL, "
                    + "`currentQuestion` INTEGER NOT NULL, "
                    + "`answersJson` TEXT, "
                    + "`updatedAt` INTEGER NOT NULL, "
                    + "PRIMARY KEY(`learnerId`), "
                    + "FOREIGN KEY(`learnerId`) REFERENCES `learners`(`learnerId`) "
                    + "ON UPDATE NO ACTION ON DELETE CASCADE)");
        }
    };

    static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `learner_level_history` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`learnerId` INTEGER NOT NULL, `previousLevel` TEXT, "
                    + "`newLevel` TEXT NOT NULL, `changeType` TEXT NOT NULL, "
                    + "`assessmentAttemptId` INTEGER, `score` INTEGER, "
                    + "`changedAt` INTEGER NOT NULL, "
                    + "FOREIGN KEY(`learnerId`) REFERENCES `learners`(`learnerId`) "
                    + "ON UPDATE NO ACTION ON DELETE CASCADE)");
            database.execSQL("CREATE INDEX IF NOT EXISTS "
                    + "`index_learner_level_history_learnerId` "
                    + "ON `learner_level_history` (`learnerId`)");
            database.execSQL("CREATE INDEX IF NOT EXISTS "
                    + "`index_learner_level_history_learnerId_changedAt` "
                    + "ON `learner_level_history` (`learnerId`, `changedAt`)");

            database.execSQL("CREATE TABLE IF NOT EXISTS `learner_level_progress` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`learnerId` INTEGER NOT NULL, `level` TEXT NOT NULL, "
                    + "`totalRequiredLessons` INTEGER NOT NULL, "
                    + "`completedLessons` INTEGER NOT NULL, "
                    + "`completionPercentage` INTEGER NOT NULL, "
                    + "`advancementTestUnlocked` INTEGER NOT NULL, "
                    + "`advancementTestPassed` INTEGER NOT NULL, "
                    + "`bestAdvancementScore` INTEGER NOT NULL, "
                    + "`startedAt` INTEGER NOT NULL, `completedAt` INTEGER, "
                    + "`status` TEXT NOT NULL, "
                    + "FOREIGN KEY(`learnerId`) REFERENCES `learners`(`learnerId`) "
                    + "ON UPDATE NO ACTION ON DELETE CASCADE)");
            database.execSQL("CREATE INDEX IF NOT EXISTS "
                    + "`index_learner_level_progress_learnerId` "
                    + "ON `learner_level_progress` (`learnerId`)");
            database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS "
                    + "`index_learner_level_progress_learnerId_level` "
                    + "ON `learner_level_progress` (`learnerId`, `level`)");

            database.execSQL("CREATE TABLE IF NOT EXISTS `advancement_tests` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`sourceLevel` TEXT NOT NULL, `targetLevel` TEXT NOT NULL, "
                    + "`passingScore` INTEGER NOT NULL, `active` INTEGER NOT NULL)");
            database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS "
                    + "`index_advancement_tests_sourceLevel` "
                    + "ON `advancement_tests` (`sourceLevel`)");

            database.execSQL("CREATE TABLE IF NOT EXISTS `advancement_test_questions` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`advancementTestId` INTEGER NOT NULL, "
                    + "`questionType` TEXT NOT NULL, `prompt` TEXT NOT NULL, "
                    + "`optionsJson` TEXT NOT NULL, `correctAnswer` TEXT NOT NULL, "
                    + "`explanation` TEXT NOT NULL, `skillCategory` TEXT NOT NULL, "
                    + "`position` INTEGER NOT NULL, "
                    + "FOREIGN KEY(`advancementTestId`) REFERENCES `advancement_tests`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE CASCADE)");
            database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS "
                    + "`index_advancement_test_questions_advancementTestId_position` "
                    + "ON `advancement_test_questions` (`advancementTestId`, `position`)");

            database.execSQL("CREATE TABLE IF NOT EXISTS `advancement_test_attempts` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`learnerId` INTEGER NOT NULL, `advancementTestId` INTEGER NOT NULL, "
                    + "`score` INTEGER NOT NULL, `totalQuestions` INTEGER NOT NULL, "
                    + "`correctAnswers` INTEGER NOT NULL, `passed` INTEGER NOT NULL, "
                    + "`answersJson` TEXT NOT NULL, `attemptedAt` INTEGER NOT NULL, "
                    + "FOREIGN KEY(`learnerId`) REFERENCES `learners`(`learnerId`) "
                    + "ON UPDATE NO ACTION ON DELETE CASCADE, "
                    + "FOREIGN KEY(`advancementTestId`) REFERENCES `advancement_tests`(`id`) "
                    + "ON UPDATE NO ACTION ON DELETE RESTRICT)");
            database.execSQL("CREATE INDEX IF NOT EXISTS "
                    + "`index_advancement_test_attempts_learnerId` "
                    + "ON `advancement_test_attempts` (`learnerId`)");
            database.execSQL("CREATE INDEX IF NOT EXISTS "
                    + "`index_advancement_test_attempts_advancementTestId` "
                    + "ON `advancement_test_attempts` (`advancementTestId`)");
            database.execSQL("CREATE INDEX IF NOT EXISTS "
                    + "`index_advancement_test_attempts_learnerId_attemptedAt` "
                    + "ON `advancement_test_attempts` (`learnerId`, `attemptedAt`)");

            database.execSQL("CREATE TABLE IF NOT EXISTS `learner_performance_history` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`learnerId` INTEGER NOT NULL, `level` TEXT NOT NULL, "
                    + "`assessmentType` TEXT NOT NULL, `assessmentId` INTEGER NOT NULL, "
                    + "`score` INTEGER NOT NULL, `skillCategory` TEXT NOT NULL, "
                    + "`createdAt` INTEGER NOT NULL, "
                    + "FOREIGN KEY(`learnerId`) REFERENCES `learners`(`learnerId`) "
                    + "ON UPDATE NO ACTION ON DELETE CASCADE)");
            database.execSQL("CREATE INDEX IF NOT EXISTS "
                    + "`index_learner_performance_history_learnerId_createdAt` "
                    + "ON `learner_performance_history` (`learnerId`, `createdAt`)");
            database.execSQL("CREATE INDEX IF NOT EXISTS "
                    + "`index_learner_performance_history_learnerId_level_skillCategory` "
                    + "ON `learner_performance_history` "
                    + "(`learnerId`, `level`, `skillCategory`)");

            database.execSQL("INSERT OR IGNORE INTO `learner_level_progress` "
                    + "(`learnerId`, `level`, `totalRequiredLessons`, `completedLessons`, "
                    + "`completionPercentage`, `advancementTestUnlocked`, "
                    + "`advancementTestPassed`, `bestAdvancementScore`, `startedAt`, "
                    + "`completedAt`, `status`) "
                    + "SELECT l.`learnerId`, lessons.`level`, COUNT(lessons.`lessonId`), "
                    + "SUM(CASE WHEN progress.`completed` = 1 THEN 1 ELSE 0 END), "
                    + "CASE WHEN COUNT(lessons.`lessonId`) = 0 THEN 0 ELSE "
                    + "CAST(SUM(CASE WHEN progress.`completed` = 1 THEN 1 ELSE 0 END) "
                    + "* 100 / COUNT(lessons.`lessonId`) AS INTEGER) END, "
                    + "CASE WHEN COUNT(lessons.`lessonId`) > 0 AND "
                    + "SUM(CASE WHEN progress.`completed` = 1 THEN 1 ELSE 0 END) "
                    + "= COUNT(lessons.`lessonId`) THEN 1 ELSE 0 END, "
                    + "0, 0, COALESCE(MIN(progress.`lastViewedAt`), l.`createdAt`), "
                    + "CASE WHEN COUNT(lessons.`lessonId`) > 0 AND "
                    + "SUM(CASE WHEN progress.`completed` = 1 THEN 1 ELSE 0 END) "
                    + "= COUNT(lessons.`lessonId`) THEN "
                    + "MAX(CASE WHEN progress.`completed` = 1 "
                    + "THEN progress.`completedAt` END) ELSE NULL END, "
                    + "CASE WHEN COUNT(lessons.`lessonId`) > 0 AND "
                    + "SUM(CASE WHEN progress.`completed` = 1 THEN 1 ELSE 0 END) "
                    + "= COUNT(lessons.`lessonId`) THEN 'READY' ELSE 'ACTIVE' END "
                    + "FROM `learners` l JOIN `lessons` lessons ON lessons.`published` = 1 "
                    + "LEFT JOIN `lesson_progress` progress ON "
                    + "progress.`learnerId` = l.`learnerId` "
                    + "AND progress.`lessonId` = lessons.`lessonId` "
                    + "WHERE lessons.`level` IN ('A1', 'A2', 'B1', 'B2') "
                    + "AND lessons.`languageCode` = 'en' "
                    + "GROUP BY l.`learnerId`, lessons.`level`");

            database.execSQL("INSERT OR IGNORE INTO `learner_level_progress` "
                    + "(`learnerId`, `level`, `totalRequiredLessons`, `completedLessons`, "
                    + "`completionPercentage`, `advancementTestUnlocked`, "
                    + "`advancementTestPassed`, `bestAdvancementScore`, `startedAt`, "
                    + "`completedAt`, `status`) "
                    + "SELECT `learnerId`, `level`, 0, 0, 0, 0, 0, 0, `createdAt`, NULL, "
                    + "'ACTIVE' FROM `learners` "
                    + "WHERE `level` IN ('A1', 'A2', 'B1', 'B2')");

            database.execSQL("INSERT INTO `learner_level_history` "
                    + "(`learnerId`, `previousLevel`, `newLevel`, `changeType`, "
                    + "`assessmentAttemptId`, `score`, `changedAt`) "
                    + "SELECT `learnerId`, NULL, `level`, 'INITIAL_PLACEMENT', NULL, NULL, "
                    + "`createdAt` FROM `learners` "
                    + "WHERE `level` IN ('A1', 'A2', 'B1', 'B2')");

            database.execSQL("INSERT OR IGNORE INTO `advancement_tests` "
                    + "(`sourceLevel`, `targetLevel`, `passingScore`, `active`) VALUES "
                    + "('A1', 'A2', 80, 1), ('A2', 'B1', 80, 1), "
                    + "('B1', 'B2', 80, 1), ('B2', 'COMPLETED', 80, 1)");
        }
    };

    private static volatile AppDatabase instance;

    public abstract LearnerDao learnerDao();

    public abstract LessonDao lessonDao();

    public abstract VocabularyDao vocabularyDao();

    public abstract ExerciseDao exerciseDao();

    public abstract ExerciseAttemptDao exerciseAttemptDao();

    public abstract QuizDao quizDao();

    public abstract QuizQuestionDao quizQuestionDao();

    public abstract QuizAttemptDao quizAttemptDao();

    public abstract FavoriteDao favoriteDao();

    public abstract LessonProgressDao lessonProgressDao();

    public abstract NotificationDao notificationDao();

    public abstract StudyReminderPreferenceDao studyReminderPreferenceDao();

    public abstract DeletedSeedLessonDao deletedSeedLessonDao();

    public abstract LearningGoalDao learningGoalDao();

    public abstract PlacementTestResultDao placementTestResultDao();

    public abstract PlacementTestProgressDao placementTestProgressDao();

    public abstract LearnerLevelHistoryDao learnerLevelHistoryDao();

    public abstract LearnerLevelProgressDao learnerLevelProgressDao();

    public abstract AdvancementTestDao advancementTestDao();

    public abstract AdvancementTestQuestionDao advancementTestQuestionDao();

    public abstract AdvancementTestAttemptDao advancementTestAttemptDao();

    public abstract LearnerPerformanceHistoryDao learnerPerformanceHistoryDao();

    public static AppDatabase getDatabase(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "fluently_english_database"
                    ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4,
                            MIGRATION_4_5, MIGRATION_5_6).build();
                }
            }
        }
        return instance;
    }
}
