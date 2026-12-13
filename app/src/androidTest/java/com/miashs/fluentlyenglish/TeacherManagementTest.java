package com.miashs.fluentlyenglish;

import android.content.Context;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.Espresso;
import androidx.test.espresso.action.ViewActions;
import androidx.test.espresso.assertion.ViewAssertions;
import androidx.test.espresso.matcher.ViewMatchers;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.miashs.fluentlyenglish.auth.SessionManager;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;
import com.miashs.fluentlyenglish.data.database.LessonContentSeeder;
import com.miashs.fluentlyenglish.data.entity.DeletedSeedLesson;
import com.miashs.fluentlyenglish.data.entity.Learner;
import com.miashs.fluentlyenglish.data.entity.Lesson;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.hamcrest.Matchers.allOf;

@RunWith(AndroidJUnit4.class)
public class TeacherManagementTest {

    @Test
    public void teacherCanCreateEditAndDeleteLessons() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        AppLanguage.setLanguage(context, AppLanguage.ENGLISH);
        AppDatabase database = AppDatabase.getDatabase(context);
        int teacherId = createAccount(database, Learner.ROLE_TEACHER);
        SessionManager sessions = new SessionManager(context);
        sessions.saveSession(teacherId);
        String originalTitle = "Teacher CRUD " + System.currentTimeMillis();
        String editedTitle = originalTitle + " updated";

        try (ActivityScenario<TeacherDashboardActivity> scenario =
                     ActivityScenario.launch(TeacherDashboardActivity.class)) {
            waitForVisible(R.id.teacherAddLesson);
            Espresso.onView(withId(R.id.teacherAddLesson)).perform(ViewActions.click());
            enterText(R.id.teacherEditorTitle, originalTitle);
            enterText(R.id.teacherEditorDescription, "A teacher-created lesson.");
            enterText(R.id.teacherEditorExplanation, "Use a simple greeting.");
            enterText(R.id.teacherEditorExamples, "Hello. | مرحبًا.");
            enterText(R.id.teacherEditorVocabulary,
                    "hello | مرحبًا | heh-low | Hello there.");
            Espresso.closeSoftKeyboard();
            Espresso.onView(withId(android.R.id.button1)).perform(ViewActions.click());

            Lesson created = waitForLesson(database, originalTitle, true);
            assertNotNull(created);
            assertEquals("A1", created.getLevel());
            org.json.JSONObject lessonContent = new org.json.JSONObject(created.getContent());
            assertEquals("Use a simple greeting.",
                    lessonContent.getString("explanation"));
            assertEquals("مرحبًا.", lessonContent.getJSONArray("examples")
                    .getJSONObject(0).getString("arabic"));
            assertEquals(1, DatabaseExecutor.get().submit(() ->
                    database.vocabularyDao().getByLesson(created.getLessonId()).size())
                    .get(30, TimeUnit.SECONDS).intValue());

            Espresso.onView(allOf(withId(R.id.teacherEditLesson),
                            isDescendantOfA(allOf(isAssignableFrom(
                                    com.google.android.material.card.MaterialCardView.class),
                                    hasDescendant(ViewMatchers.withText(originalTitle))))))
                    .perform(ViewActions.scrollTo(), ViewActions.click());
            Espresso.onView(withId(R.id.teacherEditorTitle))
                    .perform(ViewActions.clearText(), ViewActions.typeText(editedTitle));
            Espresso.closeSoftKeyboard();
            Espresso.onView(withId(android.R.id.button1)).perform(ViewActions.click());
            Lesson edited = waitForLesson(database, editedTitle, true);
            assertNotNull(edited);
            assertEquals(created.getLessonId(), edited.getLessonId());

            Espresso.onView(allOf(withId(R.id.teacherDeleteLesson),
                            isDescendantOfA(allOf(isAssignableFrom(
                                    com.google.android.material.card.MaterialCardView.class),
                                    hasDescendant(ViewMatchers.withText(editedTitle))))))
                    .perform(ViewActions.scrollTo(), ViewActions.click());
            Espresso.onView(withId(android.R.id.button1)).perform(ViewActions.click());
            assertNull(waitForLesson(database, editedTitle, false));

            DatabaseExecutor.get().submit(() -> LessonContentSeeder.seedIfNeeded(database))
                    .get(30, TimeUnit.SECONDS);
            assertNull(findLesson(database, editedTitle));

            DatabaseExecutor.get().submit(() -> {
                Lesson seeded = null;
                for (Lesson candidate : database.lessonDao().getPublished("A1", "en")) {
                    if ("Greetings and introductions".equals(candidate.getTitle())) {
                        seeded = candidate;
                        break;
                    }
                }
                if (seeded == null) {
                    throw new AssertionError("Expected a seeded lesson.");
                }
                Lesson seedToDelete = seeded;
                database.runInTransaction(() -> {
                    database.deletedSeedLessonDao().insert(new DeletedSeedLesson(
                            seedToDelete.getLevel(), seedToDelete.getLanguageCode(),
                            seedToDelete.getTitle(), System.currentTimeMillis()));
                    database.lessonDao().delete(seedToDelete);
                });
                LessonContentSeeder.seedIfNeeded(database);
            }).get(30, TimeUnit.SECONDS);
            assertNull(findLesson(database, "Greetings and introductions"));
        } finally {
            sessions.clearSession();
            deleteAccount(database, teacherId);
        }
    }

    @Test
    public void learnerCannotOpenTeacherDashboardOrManagementControls() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        AppLanguage.setLanguage(context, AppLanguage.ENGLISH);
        AppDatabase database = AppDatabase.getDatabase(context);
        int learnerId = createAccount(database, Learner.ROLE_LEARNER);
        SessionManager sessions = new SessionManager(context);
        sessions.saveSession(learnerId);
        try (ActivityScenario<TeacherDashboardActivity> ignored =
                     ActivityScenario.launch(TeacherDashboardActivity.class)) {
            waitForVisible(R.id.bottomNavigation);
            Espresso.onView(withId(R.id.nav_home)).check(ViewAssertions.matches(
                    ViewMatchers.isDisplayed()));
            Espresso.onView(withId(R.id.teacherAddLesson))
                    .check(ViewAssertions.doesNotExist());
        } finally {
            sessions.clearSession();
            deleteAccount(database, learnerId);
        }
    }

    @Test
    public void preassignedTeacherSessionRoutesToDedicatedDashboard() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        AppLanguage.setLanguage(context, AppLanguage.ENGLISH);
        AppDatabase database = AppDatabase.getDatabase(context);
        int teacherId = createAccount(database, Learner.ROLE_TEACHER);
        SessionManager sessions = new SessionManager(context);
        sessions.saveSession(teacherId);
        try (ActivityScenario<MainActivity> ignored =
                     ActivityScenario.launch(MainActivity.class)) {
            waitForVisible(R.id.teacherAddLesson);
            Espresso.onView(withId(R.id.teacherWelcome))
                    .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));
            Espresso.onView(withId(R.id.bottomNavigation))
                    .check(ViewAssertions.doesNotExist());
        } finally {
            sessions.clearSession();
            deleteAccount(database, teacherId);
        }
    }

    private static void enterText(int id, String value) {
        Espresso.onView(withId(id))
                .perform(ViewActions.click(), ViewActions.replaceText(value));
    }

    private static void waitForVisible(int viewId) throws InterruptedException {
        for (int attempt = 0; attempt < 60; attempt++) {
            try {
                Espresso.onView(withId(viewId))
                        .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));
                return;
            } catch (AssertionError | RuntimeException exception) {
                Thread.sleep(100);
            }
        }
        Espresso.onView(withId(viewId)).check(ViewAssertions.matches(ViewMatchers.isDisplayed()));
    }

    private static Lesson waitForLesson(AppDatabase database, String title, boolean exists)
            throws Exception {
        Lesson lesson = null;
        for (int attempt = 0; attempt < 60; attempt++) {
            lesson = findLesson(database, title);
            if ((lesson != null) == exists) {
                return lesson;
            }
            Thread.sleep(100);
        }
        return lesson;
    }

    private static Lesson findLesson(AppDatabase database, String title) throws Exception {
        List<Lesson> lessons = DatabaseExecutor.get().submit(() ->
                database.lessonDao().getAllForTeacher()).get(30, TimeUnit.SECONDS);
        for (Lesson lesson : lessons) {
            if (title.equals(lesson.getTitle())) {
                return lesson;
            }
        }
        return null;
    }

    private static int createAccount(AppDatabase database, String role) throws Exception {
        long seed = System.currentTimeMillis();
        long id = DatabaseExecutor.get().submit(() -> database.learnerDao().insert(
                new Learner(0, "Test " + role, 28, "A1", role.toLowerCase() + seed
                        + "@example.test", "hash", "salt", role, "en", seed)))
                .get(30, TimeUnit.SECONDS);
        return (int) id;
    }

    private static void deleteAccount(AppDatabase database, int learnerId) throws Exception {
        DatabaseExecutor.get().submit(() -> {
            Learner learner = database.learnerDao().getById(learnerId);
            if (learner != null) {
                database.learnerDao().delete(learner);
            }
        }).get(30, TimeUnit.SECONDS);
    }
}
