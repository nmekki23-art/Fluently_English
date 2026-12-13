package com.miashs.fluentlyenglish;

import android.content.Context;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.Espresso;
import androidx.test.espresso.action.ViewActions;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.miashs.fluentlyenglish.auth.SessionManager;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;
import com.miashs.fluentlyenglish.data.database.LessonContentSeeder;
import com.miashs.fluentlyenglish.data.entity.Exercise;
import com.miashs.fluentlyenglish.data.entity.ExerciseAttempt;
import com.miashs.fluentlyenglish.data.entity.Learner;
import com.miashs.fluentlyenglish.data.entity.Lesson;
import com.miashs.fluentlyenglish.data.entity.LessonProgress;
import com.miashs.fluentlyenglish.data.entity.Quiz;
import com.miashs.fluentlyenglish.data.entity.QuizAttempt;
import com.miashs.fluentlyenglish.data.entity.QuizQuestion;

import org.json.JSONArray;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.hamcrest.Matchers.containsString;

@RunWith(AndroidJUnit4.class)
public class PracticeNavigationTest {

    @Test
    public void completesExercisesWithFeedbackAndPersistsProgress() throws Exception {
        TestLearner learner = createLearner();
        try (ActivityScenario<MainActivity> scenario =
                     ActivityScenario.launch(MainActivity.class)) {
            waitForDashboard(scenario);
            openGreetingsExercises(scenario);
            Espresso.onView(withText("مرحبا")).perform(click());
            submitAndAdvance();
            Espresso.onView(withText("False")).perform(click());
            submitAndAdvance();
            Espresso.onView(withId(R.id.practiceAnswerInput))
                    .perform(typeText("Hello"), ViewActions.closeSoftKeyboard());
            Espresso.onView(withId(R.id.practiceSubmitButton))
                    .perform(ViewActions.scrollTo(), click());
            Espresso.onView(withId(R.id.practiceFeedback))
                    .check(matches(withText(containsString(
                            learner.context.getString(R.string.answer_correct)))));
            Espresso.onView(withId(R.id.practiceNextButton))
                    .perform(ViewActions.scrollTo(), click());
            waitForView(R.id.resultsPercentage);

            List<ExerciseAttempt> attempts = DatabaseExecutor.get().submit(() ->
                    learner.database.exerciseAttemptDao()
                            .getForExercises(learner.id, learner.exerciseIds))
                    .get(30, TimeUnit.SECONDS);
            assertEquals(3, attempts.size());
            for (ExerciseAttempt attempt : attempts) {
                assertTrue(attempt.isCorrect());
            }
            LessonProgress progress = DatabaseExecutor.get().submit(() ->
                    learner.database.lessonProgressDao().getForLesson(
                            learner.id, learner.lessonId)).get(30, TimeUnit.SECONDS);
            assertTrue(progress != null && progress.isCompleted());
        } finally {
            learner.cleanup();
        }
    }

    @Test
    public void completesQuizAndRestoresSavedAttemptOnLevelScreen() throws Exception {
        TestLearner learner = createLearner();
        try (ActivityScenario<MainActivity> ignored =
                     ActivityScenario.launch(MainActivity.class)) {
            waitForDashboard(ignored);
            Espresso.onView(withId(R.id.nav_lessons)).perform(click());
            Espresso.onView(withId(R.id.levelA1)).perform(click());
            waitForView(R.id.openLevelQuizButton);

            Quiz quiz = learner.quiz;
            List<QuizQuestion> questions = DatabaseExecutor.get().submit(() ->
                    learner.database.quizQuestionDao().getByQuiz(quiz.getQuizId()))
                    .get(30, TimeUnit.SECONDS);
            Espresso.onView(withId(R.id.openLevelQuizButton)).perform(click());
            for (int index = 0; index < questions.size(); index++) {
                JSONArray options = new JSONArray(questions.get(index).getOptionsJson());
                Espresso.onView(withText(options.getString(
                        questions.get(index).getCorrectAnswerIndex()))).perform(click());
                Espresso.onView(withId(R.id.practiceSubmitButton))
                        .perform(ViewActions.scrollTo(), click());
                waitForView(R.id.practiceNextButton);
                Espresso.onView(withId(R.id.practiceNextButton))
                        .perform(ViewActions.scrollTo(), click());
            }
            waitForText("100%");

            List<QuizAttempt> attempts = DatabaseExecutor.get().submit(() ->
                    learner.database.quizAttemptDao().getByLearnerAndQuiz(
                            learner.id, quiz.getQuizId())).get(30, TimeUnit.SECONDS);
            assertEquals(1, attempts.size());
            assertEquals(100, attempts.get(0).getScore());
            assertEquals(4, attempts.get(0).getCorrectAnswers());

            Espresso.onView(withId(R.id.resultsBackToLessonsButton)).perform(click());
            Espresso.onView(withId(R.id.levelQuizStatus))
                    .check(matches(withText(containsString(learner.context.getString(
                            R.string.quiz_latest_result, 100, 1)))));
        } finally {
            learner.cleanup();
        }
    }

    private static void openGreetingsExercises(ActivityScenario<MainActivity> scenario)
            throws Exception {
        // The helper uses the named seed lesson, not whichever lesson sorts first in the UI.
        waitForDashboard(scenario);
        Espresso.onView(withId(R.id.nav_lessons)).perform(click());
        Espresso.onView(withId(R.id.levelA1)).perform(click());
        waitForText("Greetings and introductions");
        Espresso.onView(withText("Greetings and introductions")).perform(click());
        Espresso.onView(withId(R.id.startExercisesButton))
                .perform(ViewActions.scrollTo(), click());
        waitForText("What does “Hello” mean in Arabic?");
    }

    private static void submitAndAdvance() throws InterruptedException {
        Espresso.onView(withId(R.id.practiceSubmitButton))
                .perform(ViewActions.scrollTo(), click());
        Espresso.onView(withId(R.id.practiceFeedback))
                .check(matches(withText(containsString(
                        InstrumentationRegistry.getInstrumentation().getTargetContext()
                                .getString(R.string.answer_correct)))));
        Espresso.onView(withId(R.id.practiceNextButton))
                .perform(ViewActions.scrollTo(), click());
    }

    private static TestLearner createLearner() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        AppLanguage.setLanguage(context, AppLanguage.ENGLISH);
        AppDatabase database = AppDatabase.getDatabase(context);
        SessionManager sessionManager = new SessionManager(context);
        sessionManager.clearSession();
        String email = "phase5-" + System.currentTimeMillis() + "@example.test";
        long id = DatabaseExecutor.get().submit(() -> {
            LessonContentSeeder.seedIfNeeded(database);
            return database.learnerDao().insert(new Learner(
                    0, "Practice Test", 25, "A1", email, "hash", "salt",
                    Learner.ROLE_LEARNER, "ar", System.currentTimeMillis()));
        }).get(30, TimeUnit.SECONDS);
        sessionManager.saveSession((int) id);
        List<Lesson> lessons = DatabaseExecutor.get().submit(() ->
                database.lessonDao().getPublished("A1", "en")).get(30, TimeUnit.SECONDS);
        Lesson greetings = null;
        Quiz quiz = null;
        for (Lesson lesson : lessons) {
            if ("Greetings and introductions".equals(lesson.getTitle())) {
                greetings = lesson;
            }
            for (Quiz candidate : DatabaseExecutor.get().submit(() ->
                    database.quizDao().getByLesson(lesson.getLessonId(), "en"))
                    .get(30, TimeUnit.SECONDS)) {
                if ("A1 Level Check".equals(candidate.getTitle())) {
                    quiz = candidate;
                }
            }
        }
        if (greetings == null || quiz == null) {
            throw new AssertionError("Seed lessons or quiz are missing.");
        }
        Lesson selectedLesson = greetings;
        Quiz selectedQuiz = quiz;
        List<Integer> exerciseIds = new ArrayList<>();
        for (Exercise exercise : DatabaseExecutor.get().submit(() ->
                database.exerciseDao().getByLesson(selectedLesson.getLessonId()))
                .get(30, TimeUnit.SECONDS)) {
            exerciseIds.add(exercise.getExerciseId());
        }
        return new TestLearner(context, database, sessionManager, (int) id,
                selectedLesson.getLessonId(), selectedQuiz, exerciseIds);
    }

    private static void waitForDashboard(ActivityScenario<MainActivity> scenario)
            throws InterruptedException {
        for (int attempt = 0; attempt < 50; attempt++) {
            boolean[] ready = {false};
            scenario.onActivity(activity -> {
                BottomNavigationView navigation = activity.findViewById(R.id.bottomNavigation);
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

    private static final class TestLearner {
        private final Context context;
        private final AppDatabase database;
        private final SessionManager sessionManager;
        private final int id;
        private final int lessonId;
        private final Quiz quiz;
        private final List<Integer> exerciseIds;

        private TestLearner(Context context, AppDatabase database,
                            SessionManager sessionManager, int id,
                            int lessonId, Quiz quiz, List<Integer> exerciseIds) {
            this.context = context;
            this.database = database;
            this.sessionManager = sessionManager;
            this.id = id;
            this.lessonId = lessonId;
            this.quiz = quiz;
            this.exerciseIds = exerciseIds;
        }

        private void cleanup() throws Exception {
            sessionManager.clearSession();
            DatabaseExecutor.get().submit(() -> {
                Learner learner = database.learnerDao().getById(id);
                if (learner != null) {
                    database.learnerDao().delete(learner);
                }
            }).get(30, TimeUnit.SECONDS);
        }
    }
}
