package com.miashs.fluentlyenglish.learning;

import java.util.Locale;

public final class ExerciseAnswerValidator {

    public static final String TYPE_MULTIPLE_CHOICE = "multiple_choice";
    public static final String TYPE_TRUE_FALSE = "true_false";
    public static final String TYPE_FILL_BLANK = "fill_blank";

    private ExerciseAnswerValidator() {
    }

    public static boolean isEmpty(String answer) {
        return answer == null || answer.trim().isEmpty();
    }

    public static boolean isCorrect(String type, String answer, String correctAnswer) {
        if (type == null || isEmpty(answer) || isEmpty(correctAnswer)) {
            return false;
        }
        String normalizedAnswer = normalize(answer);
        String normalizedCorrect = normalize(correctAnswer);
        switch (type) {
            case TYPE_MULTIPLE_CHOICE:
            case TYPE_TRUE_FALSE:
            case TYPE_FILL_BLANK:
                return normalizedAnswer.equals(normalizedCorrect);
            default:
                return false;
        }
    }

    private static String normalize(String value) {
        return value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
