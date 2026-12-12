package com.miashs.fluentlyenglish.data.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.miashs.fluentlyenglish.data.dao.ExerciseDao;
import com.miashs.fluentlyenglish.data.dao.FavoriteDao;
import com.miashs.fluentlyenglish.data.dao.LearnerDao;
import com.miashs.fluentlyenglish.data.dao.LearningGoalDao;
import com.miashs.fluentlyenglish.data.dao.LessonDao;
import com.miashs.fluentlyenglish.data.dao.LessonProgressDao;
import com.miashs.fluentlyenglish.data.dao.NotificationDao;
import com.miashs.fluentlyenglish.data.dao.QuizAttemptDao;
import com.miashs.fluentlyenglish.data.dao.QuizDao;
import com.miashs.fluentlyenglish.data.dao.QuizQuestionDao;
import com.miashs.fluentlyenglish.data.dao.VocabularyDao;
import com.miashs.fluentlyenglish.data.entity.Exercise;
import com.miashs.fluentlyenglish.data.entity.Favorite;
import com.miashs.fluentlyenglish.data.entity.Learner;
import com.miashs.fluentlyenglish.data.entity.LearningGoal;
import com.miashs.fluentlyenglish.data.entity.Lesson;
import com.miashs.fluentlyenglish.data.entity.LessonProgress;
import com.miashs.fluentlyenglish.data.entity.Notification;
import com.miashs.fluentlyenglish.data.entity.Quiz;
import com.miashs.fluentlyenglish.data.entity.QuizAttempt;
import com.miashs.fluentlyenglish.data.entity.QuizQuestion;
import com.miashs.fluentlyenglish.data.entity.Vocabulary;

@Database(
        entities = {
                Learner.class,
                Lesson.class,
                Vocabulary.class,
                Exercise.class,
                Quiz.class,
                QuizQuestion.class,
                QuizAttempt.class,
                Favorite.class,
                LessonProgress.class,
                Notification.class,
                LearningGoal.class
        },
        version = 1,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase instance;

    public abstract LearnerDao learnerDao();

    public abstract LessonDao lessonDao();

    public abstract VocabularyDao vocabularyDao();

    public abstract ExerciseDao exerciseDao();

    public abstract QuizDao quizDao();

    public abstract QuizQuestionDao quizQuestionDao();

    public abstract QuizAttemptDao quizAttemptDao();

    public abstract FavoriteDao favoriteDao();

    public abstract LessonProgressDao lessonProgressDao();

    public abstract NotificationDao notificationDao();

    public abstract LearningGoalDao learningGoalDao();

    public static AppDatabase getDatabase(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "fluently_english_database"
                    ).build();
                }
            }
        }
        return instance;
    }
}
