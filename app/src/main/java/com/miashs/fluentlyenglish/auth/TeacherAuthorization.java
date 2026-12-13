package com.miashs.fluentlyenglish.auth;

import com.miashs.fluentlyenglish.data.entity.Learner;

public final class TeacherAuthorization {

    private TeacherAuthorization() {
    }

    public static boolean canManageEducation(String role) {
        return Learner.ROLE_TEACHER.equals(role) || Learner.ROLE_MANAGER.equals(role);
    }

    public static boolean isLearner(String role) {
        return Learner.ROLE_LEARNER.equals(role);
    }

    public static void requireTeacherOrManager(Learner learner) {
        if (learner == null || !canManageEducation(learner.getRole())) {
            throw new SecurityException("Teacher authorization is required.");
        }
    }
}
