package com.miashs.fluentlyenglish.auth;

import com.miashs.fluentlyenglish.data.entity.Learner;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TeacherAuthorizationTest {

    @Test
    public void onlyPreassignedTeacherAndManagerRolesCanManageLearning() {
        assertTrue(TeacherAuthorization.canManageEducation(Learner.ROLE_TEACHER));
        assertTrue(TeacherAuthorization.canManageEducation(Learner.ROLE_MANAGER));
        assertFalse(TeacherAuthorization.canManageEducation(Learner.ROLE_LEARNER));
        assertFalse(TeacherAuthorization.canManageEducation(null));
    }

    @Test
    public void publicRegistrationRoleCannotManageLearning() {
        Learner registeredLearner = new Learner(1, "Learner", 25, "A1",
                "learner@example.test", "hash", "salt", Learner.ROLE_LEARNER, "en", 1L);
        org.junit.Assert.assertThrows(SecurityException.class,
                () -> TeacherAuthorization.requireTeacherOrManager(registeredLearner));
        org.junit.Assert.assertThrows(SecurityException.class,
                () -> TeacherAuthorization.requireTeacherOrManager(null));
    }
}
