package com.miashs.fluentlyenglish.auth;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class AuthValidatorTest {

    @Test
    public void acceptsValidRegistrationAndLoginInputs() {
        assertEquals(
                AuthValidator.RegistrationError.NONE,
                AuthValidator.validateRegistration(
                        "A learner", "25", "learner@example.com",
                        "strongpass".toCharArray(), "strongpass".toCharArray(), "A1"
                )
        );
        assertEquals(
                AuthValidator.LoginError.NONE,
                AuthValidator.validateLogin("learner@example.com", "strongpass".toCharArray())
        );
    }

    @Test
    public void rejectsMissingRegistrationFields() {
        assertEquals(
                AuthValidator.RegistrationError.EMPTY_FIELD,
                AuthValidator.validateRegistration(
                        "", "25", "learner@example.com",
                        "strongpass".toCharArray(), "strongpass".toCharArray(), "A1"
                )
        );
    }

    @Test
    public void rejectsInvalidEmailAndAge() {
        assertEquals(
                AuthValidator.RegistrationError.INVALID_EMAIL,
                AuthValidator.validateRegistration(
                        "A learner", "25", "not-an-email",
                        "strongpass".toCharArray(), "strongpass".toCharArray(), "A1"
                )
        );
        assertEquals(
                AuthValidator.RegistrationError.INVALID_AGE,
                AuthValidator.validateRegistration(
                        "A learner", "121", "learner@example.com",
                        "strongpass".toCharArray(), "strongpass".toCharArray(), "A1"
                )
        );
        assertEquals(
                AuthValidator.RegistrationError.INVALID_AGE,
                AuthValidator.validateRegistration(
                        "A learner", "four", "learner@example.com",
                        "strongpass".toCharArray(), "strongpass".toCharArray(), "A1"
                )
        );
    }

    @Test
    public void rejectsWeakMismatchedPasswordsAndInvalidLevel() {
        assertEquals(
                AuthValidator.RegistrationError.WEAK_PASSWORD,
                AuthValidator.validateRegistration(
                        "A learner", "25", "learner@example.com",
                        "short".toCharArray(), "short".toCharArray(), "A1"
                )
        );
        assertEquals(
                AuthValidator.RegistrationError.PASSWORD_MISMATCH,
                AuthValidator.validateRegistration(
                        "A learner", "25", "learner@example.com",
                        "strongpass".toCharArray(), "different".toCharArray(), "A1"
                )
        );
        assertEquals(
                AuthValidator.RegistrationError.INVALID_LEVEL,
                AuthValidator.validateRegistration(
                        "A learner", "25", "learner@example.com",
                        "strongpass".toCharArray(), "strongpass".toCharArray(), "C1"
                )
        );
    }

    @Test
    public void rejectsEmptyOrMalformedLoginInputs() {
        assertEquals(
                AuthValidator.LoginError.EMPTY_EMAIL,
                AuthValidator.validateLogin(" ", "strongpass".toCharArray())
        );
        assertEquals(
                AuthValidator.LoginError.EMPTY_PASSWORD,
                AuthValidator.validateLogin("learner@example.com", new char[0])
        );
        assertEquals(
                AuthValidator.LoginError.INVALID_EMAIL,
                AuthValidator.validateLogin("bad-email", "strongpass".toCharArray())
        );
    }

    @Test
    public void acceptsAgeRangeEndpointsAndEmailCase() {
        assertEquals(true, AuthValidator.isValidAge("5"));
        assertEquals(true, AuthValidator.isValidAge("120"));
        assertEquals(true, AuthValidator.isValidEmail("Learner@Example.COM"));
        assertEquals(false, AuthValidator.isValidAge("4"));
    }
}
