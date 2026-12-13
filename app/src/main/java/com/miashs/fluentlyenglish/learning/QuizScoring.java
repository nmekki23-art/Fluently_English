package com.miashs.fluentlyenglish.learning;

import java.util.List;

public final class QuizScoring {

    private QuizScoring() {
    }

    public static int percentage(int correctAnswers, int totalQuestions) {
        if (totalQuestions <= 0) {
            throw new IllegalArgumentException("A quiz must contain at least one question.");
        }
        if (correctAnswers < 0 || correctAnswers > totalQuestions) {
            throw new IllegalArgumentException("Correct answers must be within the quiz total.");
        }
        return Math.round(correctAnswers * 100f / totalQuestions);
    }

    public static int countCorrect(List<Boolean> answers) {
        if (answers == null) {
            throw new IllegalArgumentException("Answers must not be null.");
        }
        int correct = 0;
        for (Boolean answer : answers) {
            if (Boolean.TRUE.equals(answer)) {
                correct++;
            }
        }
        return correct;
    }
}
