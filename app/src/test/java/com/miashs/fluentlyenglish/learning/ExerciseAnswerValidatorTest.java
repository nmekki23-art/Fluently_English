package com.miashs.fluentlyenglish.learning;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ExerciseAnswerValidatorTest {

    @Test
    public void rejectsEmptyAnswersAndUnknownExerciseTypes() {
        assertTrue(ExerciseAnswerValidator.isEmpty(null));
        assertTrue(ExerciseAnswerValidator.isEmpty("  "));
        assertFalse(ExerciseAnswerValidator.isCorrect(
                ExerciseAnswerValidator.TYPE_FILL_BLANK, "", "hello"));
        assertFalse(ExerciseAnswerValidator.isCorrect("unsupported", "a", "a"));
    }

    @Test
    public void validatesAllSupportedAnswerTypesWithoutCaseOrSpacingSensitivity() {
        assertTrue(ExerciseAnswerValidator.isCorrect(
                ExerciseAnswerValidator.TYPE_MULTIPLE_CHOICE, "  Hello ", "hello"));
        assertTrue(ExerciseAnswerValidator.isCorrect(
                ExerciseAnswerValidator.TYPE_TRUE_FALSE, "TRUE", "true"));
        assertTrue(ExerciseAnswerValidator.isCorrect(
                ExerciseAnswerValidator.TYPE_FILL_BLANK, "nice   to meet you",
                "Nice to meet you"));
        assertFalse(ExerciseAnswerValidator.isCorrect(
                ExerciseAnswerValidator.TYPE_FILL_BLANK, "goodbye", "hello"));
    }
}
