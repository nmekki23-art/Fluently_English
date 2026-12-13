package com.miashs.fluentlyenglish.learning;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

public class QuizScoringTest {

    @Test
    public void calculatesQuizScoreAndCorrectAnswerCount() {
        assertEquals(75, QuizScoring.percentage(3, 4));
        assertEquals(0, QuizScoring.percentage(0, 4));
        assertEquals(100, QuizScoring.percentage(4, 4));
        assertEquals(2, QuizScoring.countCorrect(Arrays.asList(true, false, true)));
        assertEquals(0, QuizScoring.countCorrect(Collections.emptyList()));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsQuizWithoutQuestions() {
        QuizScoring.percentage(0, 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsScoresOutsideQuizTotal() {
        QuizScoring.percentage(5, 4);
    }
}
