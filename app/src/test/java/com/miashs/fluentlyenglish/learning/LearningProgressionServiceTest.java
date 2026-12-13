package com.miashs.fluentlyenglish.learning;

import com.miashs.fluentlyenglish.data.entity.AdvancementTestQuestion;
import com.miashs.fluentlyenglish.data.entity.LearnerPerformanceHistory;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class LearningProgressionServiceTest {

    @Test
    public void advancementScoreUsesExactCorrectAnswerCount() {
        List<AdvancementTestQuestion> questions = new ArrayList<>();
        List<String> answers = new ArrayList<>();
        for (int index = 0; index < 7; index++) {
            questions.add(new AdvancementTestQuestion(0, 1,
                    AdvancementTestQuestion.TYPE_FILL_BLANK,
                    "Question " + index, "[]", "answer" + index, "", "Grammar", index));
            answers.add(index < 5 ? "answer" + index : "wrong");
        }

        assertEquals(71, LearningProgressionService.score(questions, answers));
    }

    @Test
    public void nextLevelStopsAfterB2() {
        assertEquals("A2", LearningProgressionService.nextLevel("A1"));
        assertEquals("B1", LearningProgressionService.nextLevel("A2"));
        assertEquals("B2", LearningProgressionService.nextLevel("B1"));
        assertEquals("COMPLETED", LearningProgressionService.nextLevel("B2"));
    }

    @Test
    public void onePoorAssessmentDoesNotSignalDecline() {
        assertEquals("STABLE", LearningProgressionService.performanceFeedback(
                Collections.singletonList(performance(25))));
        assertEquals("STABLE", LearningProgressionService.performanceFeedback(
                Arrays.asList(performance(25), performance(35))));
    }

    @Test
    public void sustainedLowScoresRecommendRevisionAndTrendCanImprove() {
        assertEquals("REVISION", LearningProgressionService.performanceFeedback(Arrays.asList(
                performance(30), performance(40), performance(45),
                performance(88), performance(86), performance(84))));
        assertEquals("IMPROVING", LearningProgressionService.performanceFeedback(Arrays.asList(
                performance(90), performance(88), performance(89),
                performance(50), performance(45), performance(40))));
    }

    @Test
    public void reassessmentRequiresThreeConsecutiveLowAssessments() {
        assertEquals(false, LearningProgressionService.shouldOfferReassessment(
                Arrays.asList(performance(45), performance(49), performance(50))));
        assertEquals(true, LearningProgressionService.shouldOfferReassessment(
                Arrays.asList(performance(45), performance(49), performance(30))));
    }

    private LearnerPerformanceHistory performance(int score) {
        return new LearnerPerformanceHistory(0, 1, "A1", "QUIZ", 1, score,
                "OVERALL", score);
    }
}
