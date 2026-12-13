package com.miashs.fluentlyenglish.learning;

import com.miashs.fluentlyenglish.data.entity.Exercise;
import com.miashs.fluentlyenglish.data.entity.ExerciseAttempt;
import com.miashs.fluentlyenglish.data.entity.Lesson;
import com.miashs.fluentlyenglish.data.entity.LessonProgress;
import com.miashs.fluentlyenglish.data.entity.Quiz;
import com.miashs.fluentlyenglish.data.entity.QuizAttempt;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LearningProgressSummaryTest {

    @Test
    public void calculatesLearnerMetricsFromSavedRecords() {
        Lesson a1One = lesson(1, "A1", "A1 lesson one");
        Lesson a1Two = lesson(2, "A1", "A1 lesson two");
        Lesson a2One = lesson(3, "A2", "A2 lesson one");
        Lesson b1One = lesson(4, "B1", "B1 lesson one");
        Exercise exerciseOne = exercise(10, 1);
        Exercise exerciseTwo = exercise(11, 3);
        Quiz quiz = new Quiz(20, 1, "en", "A1 Check", 70);

        LearningProgressSummary summary = LearningProgressSummary.calculate(
                Arrays.asList(a1One, a1Two, a2One, b1One),
                Arrays.asList(
                        new LessonProgress(1, 7, 1, true, 100, 100L),
                        new LessonProgress(2, 7, 3, true, 200, 200L),
                        new LessonProgress(3, 7, 999, true, 300, 300L)),
                Arrays.asList(exerciseOne, exerciseTwo),
                Arrays.asList(
                        new ExerciseAttempt(1, 7, 10, true, 400),
                        new ExerciseAttempt(2, 7, 11, false, 500)),
                Collections.singletonList(quiz),
                Arrays.asList(
                        new QuizAttempt(1, 7, 20, 80, 4, 3, 600),
                        new QuizAttempt(2, 7, 20, 60, 4, 2, 700),
                        new QuizAttempt(3, 7, 20, 100, 4, 4, 800)));

        assertEquals(2, summary.getCompletedLessons());
        assertEquals(4, summary.getTotalLessons());
        assertEquals(2, summary.getRemainingLessons());
        assertEquals(50, summary.getOverallPercentage());
        assertEquals(2, summary.getCompletedExercises());
        assertEquals(3, summary.getQuizAttempts());
        assertEquals(80, summary.getAverageQuizScore());
        assertEquals(1, summary.getLevelProgress("A1").getCompleted());
        assertEquals(2, summary.getLevelProgress("A1").getTotal());
        assertEquals(50, summary.getLevelProgress("A1").getPercentage());
        assertEquals(1, summary.getLevelProgress("A2").getCompleted());
        assertEquals(0, summary.getLevelProgress("B2").getTotal());
        assertEquals(5, summary.getRecentActivities().size());
        assertTrue(summary.getRecentActivities().get(0).getTimestamp() >= 700);
    }

    @Test
    public void emptyRecordsDoNotInventScoresOrActivity() {
        LearningProgressSummary summary = LearningProgressSummary.calculate(
                Collections.singletonList(lesson(1, "A1", "A1 lesson")),
                Collections.emptyList(), Collections.emptyList(), Collections.emptyList(),
                Collections.emptyList(), Collections.emptyList());

        assertEquals(0, summary.getCompletedLessons());
        assertEquals(1, summary.getRemainingLessons());
        assertEquals(0, summary.getOverallPercentage());
        assertEquals(0, summary.getCompletedExercises());
        assertEquals(0, summary.getQuizAttempts());
        assertEquals(0, summary.getAverageQuizScore());
        assertFalse(summary.hasQuizScores());
        assertTrue(summary.getRecentActivities().isEmpty());
    }

    private static Lesson lesson(int id, String level, String title) {
        return new Lesson(id, null, level, "en", title, "", "", true, id, id);
    }

    private static Exercise exercise(int id, int lessonId) {
        return new Exercise(id, lessonId, "en", "multiple_choice", "", "[]",
                "", "", 1);
    }
}
