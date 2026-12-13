package com.miashs.fluentlyenglish;

import android.content.Context;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.Espresso;
import androidx.test.espresso.action.ViewActions;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.miashs.fluentlyenglish.auth.SessionManager;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;
import com.miashs.fluentlyenglish.data.database.LessonContentSeeder;
import com.miashs.fluentlyenglish.data.entity.Exercise;
import com.miashs.fluentlyenglish.data.entity.ExerciseAttempt;
import com.miashs.fluentlyenglish.data.entity.Favorite;
import com.miashs.fluentlyenglish.data.entity.Learner;
import com.miashs.fluentlyenglish.data.entity.Lesson;
import com.miashs.fluentlyenglish.data.entity.LessonProgress;
import com.miashs.fluentlyenglish.data.entity.Quiz;
import com.miashs.fluentlyenglish.data.entity.QuizAttempt;
import com.miashs.fluentlyenglish.data.entity.Vocabulary;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.hasSibling;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.junit.Assert.assertEquals;

@RunWith(AndroidJUnit4.class)
public class FavoritesProgressTest {

    @Test
    public void savesOpensRemovesFavoriteAndKeepsLearnersIsolated() throws Exception {
        TestData data = createTestData();
        try (ActivityScenario<MainActivity> scenario =
                     ActivityScenario.launch(MainActivity.class)) {
            waitForDashboard(scenario);
            Espresso.onView(withId(R.id.nav_lessons)).perform(click());
            Espresso.onView(withId(R.id.levelA1)).perform(click());
            waitForText(data.lesson.getTitle());
            Espresso.onView(withText(data.lesson.getTitle())).perform(click());
            Espresso.onView(withText(data.vocabulary.getWord()))
                    .check(matches(isDisplayed()));

            Espresso.onView(allOf(withId(R.id.vocabularyFavoriteButton),
                            hasSibling(withText(data.vocabulary.getWord()))))
                    .perform(ViewActions.scrollTo(), click());
            waitForText("Saved");
            List<Favorite> saved = DatabaseExecutor.get().submit(() ->
                    data.database.favoriteDao().getByLearner(data.firstLearnerId))
                    .get(30, TimeUnit.SECONDS);
            assertEquals(1, saved.size());
            long duplicateInsert = DatabaseExecutor.get().submit(() ->
                    data.database.favoriteDao().insert(new Favorite(
                            0, data.firstLearnerId, data.vocabulary.getVocabularyId(),
                            System.currentTimeMillis())))
                    .get(30, TimeUnit.SECONDS);
            assertEquals(-1L, duplicateInsert);
            assertEquals(0, DatabaseExecutor.get().submit(() ->
                    data.database.favoriteDao().getByLearner(data.secondLearnerId).size())
                    .get(30, TimeUnit.SECONDS).intValue());

            Espresso.onView(withId(R.id.nav_favorites)).perform(click());
            Espresso.onView(withText(data.vocabulary.getWord())).check(matches(isDisplayed()));
            Espresso.onView(withId(R.id.favoriteCard)).perform(click());
            Espresso.onView(withText(containsString(data.vocabulary.getTranslation())))
                    .check(matches(isDisplayed()));
            Espresso.onView(withText(containsString(data.lesson.getTitle())))
                    .check(matches(isDisplayed()));
            Espresso.onView(withText(R.string.favorite_open_lesson)).perform(click());
            Espresso.onView(withId(R.id.detailTitle))
                    .check(matches(withText(data.lesson.getTitle())));

            Espresso.onView(withId(R.id.nav_favorites)).perform(click());
            Espresso.onView(withId(R.id.favoriteRemoveButton)).perform(click());
            Espresso.onView(withId(R.id.favoritesEmptyState)).check(matches(isDisplayed()));
            assertEquals(0, DatabaseExecutor.get().submit(() ->
                    data.database.favoriteDao().getByLearner(data.firstLearnerId).size())
                    .get(30, TimeUnit.SECONDS).intValue());

            saveProgressRecords(data);
            Espresso.onView(withId(R.id.nav_progress)).perform(click());
            waitForText("80%");
            Espresso.onView(withId(R.id.progressCompletedCount))
                    .check(matches(withText("1")));
            Espresso.onView(withId(R.id.progressExerciseCount))
                    .check(matches(withText("1")));
            Espresso.onView(withId(R.id.progressQuizAttempts))
                    .check(matches(withText("1")));
            Espresso.onView(withId(R.id.progressOverallCount))
                    .check(matches(withText(containsString("1 of 8 lessons complete"))));
            Espresso.onView(withText(containsString("Lesson completed")))
                    .perform(ViewActions.scrollTo())
                    .check(matches(isDisplayed()));
        } finally {
            data.cleanup();
        }
    }

    private static TestData createTestData() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        AppDatabase database = AppDatabase.getDatabase(context);
        SessionManager sessions = new SessionManager(context);
        sessions.clearSession();
        long seed = System.currentTimeMillis();
        long[] learnerIds = DatabaseExecutor.get().submit(() -> {
            LessonContentSeeder.seedIfNeeded(database);
            long first = database.learnerDao().insert(new Learner(
                    0, "Favorite Learner", 25, "A1", "favorite-" + seed + "@example.test",
                    "hash", "salt", Learner.ROLE_LEARNER, "ar", seed));
            long second = database.learnerDao().insert(new Learner(
                    0, "Another Learner", 26, "A1", "other-" + seed + "@example.test",
                    "hash", "salt", Learner.ROLE_LEARNER, "ar", seed));
            return new long[]{first, second};
        }).get(30, TimeUnit.SECONDS);
        sessions.saveSession((int) learnerIds[0]);
        List<Lesson> lessons = DatabaseExecutor.get().submit(() ->
                database.lessonDao().getPublished("A1", "en")).get(30, TimeUnit.SECONDS);
        Lesson selectedLesson = null;
        for (Lesson candidate : lessons) {
            if ("Greetings and introductions".equals(candidate.getTitle())) {
                selectedLesson = candidate;
                break;
            }
        }
        if (selectedLesson == null) {
            throw new AssertionError("The A1 seed lesson is missing.");
        }
        Lesson lesson = selectedLesson;
        List<Vocabulary> words = DatabaseExecutor.get().submit(() ->
                database.vocabularyDao().getByLesson(lesson.getLessonId()))
                .get(30, TimeUnit.SECONDS);
        if (words.isEmpty()) {
            throw new AssertionError("The selected lesson has no vocabulary.");
        }
        return new TestData(database, sessions, (int) learnerIds[0], (int) learnerIds[1],
                lesson, words.get(0));
    }

    private static void saveProgressRecords(TestData data) throws Exception {
        DatabaseExecutor.get().submit(() -> {
            long now = System.currentTimeMillis();
            LessonProgress previous = data.database.lessonProgressDao()
                    .getForLesson(data.firstLearnerId, data.lesson.getLessonId());
            data.database.lessonProgressDao().save(new LessonProgress(
                    previous == null ? 0 : previous.getProgressId(),
                    data.firstLearnerId, data.lesson.getLessonId(), true, now, now));
            List<Exercise> exercises = data.database.exerciseDao()
                    .getByLesson(data.lesson.getLessonId());
            if (exercises.isEmpty()) {
                throw new AssertionError("The selected lesson has no exercises.");
            }
            data.database.exerciseAttemptDao().save(new ExerciseAttempt(
                    0, data.firstLearnerId, exercises.get(0).getExerciseId(), true, now));
            List<Quiz> quizzes = data.database.quizDao()
                    .getByLesson(data.lesson.getLessonId(), "en");
            Quiz levelQuiz = null;
            for (Quiz quiz : quizzes) {
                if ("A1 Level Check".equals(quiz.getTitle())) {
                    levelQuiz = quiz;
                    break;
                }
            }
            if (levelQuiz == null) {
                throw new AssertionError("The A1 level quiz is missing.");
            }
            data.database.quizAttemptDao().insert(new QuizAttempt(
                    0, data.firstLearnerId, levelQuiz.getQuizId(), 80, 4, 3, now));
        }).get(30, TimeUnit.SECONDS);
    }

    private static void waitForDashboard(ActivityScenario<MainActivity> scenario)
            throws InterruptedException {
        for (int attempt = 0; attempt < 50; attempt++) {
            boolean[] ready = {false};
            scenario.onActivity(activity -> {
                com.google.android.material.bottomnavigation.BottomNavigationView navigation =
                        activity.findViewById(R.id.bottomNavigation);
                ready[0] = navigation != null && navigation.isEnabled();
            });
            if (ready[0]) {
                return;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Dashboard session did not finish loading.");
    }

    private static void waitForView(int viewId) throws InterruptedException {
        for (int attempt = 0; attempt < 50; attempt++) {
            try {
                Espresso.onView(withId(viewId)).check(matches(isDisplayed()));
                return;
            } catch (AssertionError | RuntimeException ignored) {
                Thread.sleep(100);
            }
        }
        Espresso.onView(withId(viewId)).check(matches(isDisplayed()));
    }

    private static void waitForText(String text) throws InterruptedException {
        for (int attempt = 0; attempt < 50; attempt++) {
            try {
                Espresso.onView(withText(text)).check(matches(isDisplayed()));
                return;
            } catch (AssertionError | RuntimeException ignored) {
                Thread.sleep(100);
            }
        }
        Espresso.onView(withText(text)).check(matches(isDisplayed()));
    }

    private static final class TestData {
        private final AppDatabase database;
        private final SessionManager sessions;
        private final int firstLearnerId;
        private final int secondLearnerId;
        private final Lesson lesson;
        private final Vocabulary vocabulary;

        private TestData(AppDatabase database, SessionManager sessions, int firstLearnerId,
                         int secondLearnerId, Lesson lesson, Vocabulary vocabulary) {
            this.database = database;
            this.sessions = sessions;
            this.firstLearnerId = firstLearnerId;
            this.secondLearnerId = secondLearnerId;
            this.lesson = lesson;
            this.vocabulary = vocabulary;
        }

        private void cleanup() throws Exception {
            sessions.clearSession();
            DatabaseExecutor.get().submit(() -> {
                Learner first = database.learnerDao().getById(firstLearnerId);
                if (first != null) {
                    database.learnerDao().delete(first);
                }
                Learner second = database.learnerDao().getById(secondLearnerId);
                if (second != null) {
                    database.learnerDao().delete(second);
                }
            }).get(30, TimeUnit.SECONDS);
        }
    }
}
