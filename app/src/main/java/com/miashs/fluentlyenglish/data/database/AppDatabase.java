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
import com.miashs.fluentlyenglish.data.dao.FavoriteDao;
import com.miashs.fluentlyenglish.data.dao.LearnerDao;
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
import com.miashs.fluentlyenglish.data.entity.Favorite;
import com.miashs.fluentlyenglish.data.entity.Learner;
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
                PlacementTestProgress.class
        },
        version = 5,
        exportSchema = false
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

    private static final Migration MIGRATION_4_5 = new Migration(4, 5) {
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

    public static AppDatabase getDatabase(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "fluently_english_database"
                    ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4,
                            MIGRATION_4_5).build();
                }
            }
        }
        return instance;
    }
}
