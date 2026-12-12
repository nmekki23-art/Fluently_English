package com.miashs.fluentlyenglish.auth;

import android.os.Looper;

import com.miashs.fluentlyenglish.data.dao.LearnerDao;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.entity.Learner;
import com.miashs.fluentlyenglish.security.PasswordUtils;

import java.security.GeneralSecurityException;
import java.util.Locale;

public final class AuthRepository {

    public enum RegistrationStatus {
        CREATED,
        DUPLICATE_EMAIL,
        INVALID_INPUT
    }

    public enum LoginStatus {
        AUTHENTICATED,
        INCORRECT_CREDENTIALS,
        INVALID_INPUT
    }

    public static final class RegistrationResult {
        private final RegistrationStatus status;
        private final int learnerId;

        private RegistrationResult(RegistrationStatus status, int learnerId) {
            this.status = status;
            this.learnerId = learnerId;
        }

        public RegistrationStatus getStatus() {
            return status;
        }

        public int getLearnerId() {
            return learnerId;
        }
    }

    public static final class LoginResult {
        private final LoginStatus status;
        private final int learnerId;

        private LoginResult(LoginStatus status, int learnerId) {
            this.status = status;
            this.learnerId = learnerId;
        }

        public LoginStatus getStatus() {
            return status;
        }

        public int getLearnerId() {
            return learnerId;
        }
    }

    private final LearnerDao learnerDao;

    public AuthRepository(AppDatabase database) {
        if (database == null) {
            throw new IllegalArgumentException("Database must not be null.");
        }
        learnerDao = database.learnerDao();
    }

    public RegistrationResult register(String name, String ageText, String email,
                                       char[] password, char[] confirmPassword, String level)
            throws GeneralSecurityException {
        requireBackgroundThread();
        AuthValidator.RegistrationError validation = AuthValidator.validateRegistration(
                name, ageText, email, password, confirmPassword, level
        );
        if (validation != AuthValidator.RegistrationError.NONE) {
            return new RegistrationResult(RegistrationStatus.INVALID_INPUT, -1);
        }

        String normalizedEmail = normalizeEmail(email);
        if (learnerDao.getByEmail(normalizedEmail) != null) {
            return new RegistrationResult(RegistrationStatus.DUPLICATE_EMAIL, -1);
        }

        String salt = PasswordUtils.generateSalt();
        String passwordHash = PasswordUtils.hashPassword(password, salt);
        Learner learner = new Learner(
                0,
                name.trim(),
                Integer.parseInt(ageText.trim()),
                level.trim().toUpperCase(Locale.ROOT),
                normalizedEmail,
                passwordHash,
                salt,
                Learner.ROLE_LEARNER,
                "en",
                System.currentTimeMillis()
        );
        long insertedId = learnerDao.insert(learner);
        if (insertedId == -1) {
            return new RegistrationResult(RegistrationStatus.DUPLICATE_EMAIL, -1);
        }
        return new RegistrationResult(RegistrationStatus.CREATED, (int) insertedId);
    }

    public LoginResult login(String email, char[] password) throws GeneralSecurityException {
        requireBackgroundThread();
        if (AuthValidator.validateLogin(email, password) != AuthValidator.LoginError.NONE) {
            return new LoginResult(LoginStatus.INVALID_INPUT, -1);
        }

        Learner learner = learnerDao.getByEmail(normalizeEmail(email));
        if (learner == null
                || !PasswordUtils.verifyPassword(
                        password, learner.getPasswordSalt(), learner.getPasswordHash())) {
            return new LoginResult(LoginStatus.INCORRECT_CREDENTIALS, -1);
        }
        return new LoginResult(LoginStatus.AUTHENTICATED, learner.getLearnerId());
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static void requireBackgroundThread() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            throw new IllegalStateException("Authentication and database work must run off the main thread.");
        }
    }
}
