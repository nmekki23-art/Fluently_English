package com.miashs.fluentlyenglish.auth;

import android.content.Context;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.entity.Learner;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class AuthRepositoryTest {

    private AppDatabase database;
    private AuthRepository repository;
    private SessionManager sessionManager;
    private Context context;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        repository = new AuthRepository(database);
        sessionManager = new SessionManager(context);
        sessionManager.clearSession();
    }

    @After
    public void tearDown() {
        sessionManager.clearSession();
        database.close();
    }

    @Test
    public void registersLearnerAndRejectsDuplicateEmail() throws Exception {
        AuthRepository.RegistrationResult created = runInBackground(() ->
                repository.register(
                        "Test Learner", "25", "Learner@Example.com",
                        "strongpass".toCharArray(), "strongpass".toCharArray()
                )
        );
        assertEquals(AuthRepository.RegistrationStatus.CREATED, created.getStatus());

        Learner learner = runInBackground(() ->
                database.learnerDao().getById(created.getLearnerId())
        );
        assertEquals("learner@example.com", learner.getEmail());
        assertEquals(Learner.ROLE_LEARNER, learner.getRole());
        assertEquals(Learner.LEVEL_UNASSESSED, learner.getLevel());
        assertNotEquals("strongpass", learner.getPasswordHash());
        assertNotEquals("strongpass", learner.getPasswordSalt());

        AuthRepository.RegistrationResult duplicate = runInBackground(() ->
                repository.register(
                        "Another Learner", "30", "learner@example.com",
                        "strongpass".toCharArray(), "strongpass".toCharArray()
                )
        );
        assertEquals(AuthRepository.RegistrationStatus.DUPLICATE_EMAIL, duplicate.getStatus());
    }

    @Test
    public void authenticatesOnlyCorrectCredentials() throws Exception {
        AuthRepository.RegistrationResult created = runInBackground(() ->
                repository.register(
                        "Test Learner", "25", "learner@example.com",
                        "strongpass".toCharArray(), "strongpass".toCharArray()
                )
        );
        assertEquals(AuthRepository.RegistrationStatus.CREATED, created.getStatus());

        AuthRepository.LoginResult correct = runInBackground(() ->
                repository.login("LEARNER@example.com", "strongpass".toCharArray())
        );
        assertEquals(AuthRepository.LoginStatus.AUTHENTICATED, correct.getStatus());
        assertEquals(created.getLearnerId(), correct.getLearnerId());

        AuthRepository.LoginResult wrongPassword = runInBackground(() ->
                repository.login("learner@example.com", "incorrect".toCharArray())
        );
        AuthRepository.LoginResult unknownEmail = runInBackground(() ->
                repository.login("unknown@example.com", "incorrect".toCharArray())
        );
        assertEquals(AuthRepository.LoginStatus.INCORRECT_CREDENTIALS, wrongPassword.getStatus());
        assertEquals(AuthRepository.LoginStatus.INCORRECT_CREDENTIALS, unknownEmail.getStatus());
        assertEquals(-1, wrongPassword.getLearnerId());
        assertEquals(-1, unknownEmail.getLearnerId());
    }

    @Test
    public void persistsSessionAndLogoutClearsIt() {
        assertFalse(sessionManager.isLoggedIn());
        sessionManager.saveSession(27);

        SessionManager restoredSession = new SessionManager(context);
        assertTrue(restoredSession.isLoggedIn());
        assertEquals(27, restoredSession.requireCurrentLearnerId());

        restoredSession.clearSession();
        assertFalse(sessionManager.isLoggedIn());
    }

    @Test
    public void logoutDoesNotDeleteLearnerData() throws Exception {
        AuthRepository.RegistrationResult created = runInBackground(() ->
                repository.register("Persistent Learner", "25", "persistent@example.com",
                        "strongpass".toCharArray(), "strongpass".toCharArray()));
        sessionManager.saveSession(created.getLearnerId());
        sessionManager.clearSession();

        Learner persisted = runInBackground(() ->
                database.learnerDao().getById(created.getLearnerId()));
        assertFalse(sessionManager.isLoggedIn());
        assertEquals("persistent@example.com", persisted.getEmail());
    }

    @Test
    public void registrationDoesNotChangeExistingLearnerLevel() throws Exception {
        long legacyLearnerId = runInBackground(() -> database.learnerDao().insert(new Learner(
                0, "Existing Learner", 25, "B2", "existing@example.com",
                "existing-hash", "existing-salt", Learner.ROLE_LEARNER, "en", 1L)));
        AuthRepository.RegistrationResult created = runInBackground(() ->
                repository.register("New Learner", "25", "new@example.com",
                        "strongpass".toCharArray(), "strongpass".toCharArray()));

        assertEquals(AuthRepository.RegistrationStatus.CREATED, created.getStatus());
        assertEquals("B2", runInBackground(() ->
                database.learnerDao().getById((int) legacyLearnerId)).getLevel());
    }

    private static <T> T runInBackground(Callable<T> callable) throws Exception {
        FutureTask<T> task = new FutureTask<>(callable);
        Thread thread = new Thread(task, "auth-test-worker");
        thread.start();
        return task.get();
    }
}
