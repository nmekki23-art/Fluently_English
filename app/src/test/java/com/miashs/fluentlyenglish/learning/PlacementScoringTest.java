package com.miashs.fluentlyenglish.learning;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class PlacementScoringTest {

    @Test
    public void bankHasFifteenDistinctQuestionsPerLevelAndAllSkills() {
        List<PlacementQuestion> questions = PlacementQuestionBank.getQuestions();
        assertEquals(60, questions.size());
        Set<String> prompts = new HashSet<>();
        int[] levelCounts = new int[4];
        for (PlacementQuestion question : questions) {
            assertTrue(prompts.add(question.getPrompt()));
            levelCounts[levelIndex(question.getLevel())]++;
            assertEquals(4, question.getOptions().length);
        }
        assertArrayEquals(new int[]{15, 15, 15, 15}, levelCounts);
    }

    @Test
    public void questionBankProgressesFromA1ToB2() {
        List<PlacementQuestion> questions = PlacementQuestionBank.getQuestions();
        String[] levels = {"A1", "A2", "B1", "B2"};
        int lastLevel = 0;
        for (PlacementQuestion question : questions) {
            int current = levelIndex(question.getLevel());
            assertTrue(current >= lastLevel);
            lastLevel = current;
        }
        assertEquals("A1", questions.get(0).getLevel());
        assertEquals("B2", questions.get(59).getLevel());
    }

    @Test
    public void assignsHighestLevelOnlyAfterMasteryAtEveryPreviousLevel() {
        List<PlacementQuestion> questions = PlacementQuestionBank.getQuestions();
        int[] answers = allCorrect(questions);
        PlacementScoring.Result allCorrect = PlacementScoring.score(questions, answers);
        assertEquals("B2", allCorrect.getLevel());
        assertEquals(100, allCorrect.getPercentage());

        for (int index = 15; index < 30; index++) {
            answers[index] = wrongAnswer(questions.get(index));
        }
        assertEquals("A1", PlacementScoring.score(questions, answers).getLevel());

        answers = allCorrect(questions);
        for (int index = 0; index < 7; index++) {
            answers[index] = wrongAnswer(questions.get(index));
        }
        assertEquals("A1", PlacementScoring.score(questions, answers).getLevel());
        for (int index = 0; index < 15; index++) {
            answers[index] = questions.get(index).getCorrectOption();
        }
        assertEquals("B2", PlacementScoring.score(questions, answers).getLevel());
    }

    @Test
    public void eachAdvancedLevelRequiresNineOfFifteenCorrect() {
        List<PlacementQuestion> questions = PlacementQuestionBank.getQuestions();
        int[] answers = allCorrect(questions);

        makeLevelIncorrect(questions, answers, "B2", 7);
        assertEquals("B1", PlacementScoring.score(questions, answers).getLevel());
        answers = allCorrect(questions);
        makeLevelIncorrect(questions, answers, "B1", 7);
        assertEquals("A2", PlacementScoring.score(questions, answers).getLevel());
        answers = allCorrect(questions);
        makeLevelIncorrect(questions, answers, "A2", 7);
        assertEquals("A1", PlacementScoring.score(questions, answers).getLevel());
    }

    @Test
    public void reportsSkillPerformanceAcrossAllLevels() {
        List<PlacementQuestion> questions = PlacementQuestionBank.getQuestions();
        PlacementScoring.Result result = PlacementScoring.score(questions, allCorrect(questions));
        assertEquals(5, result.getSkillScores().size());
        for (PlacementScoring.SkillScore skill : result.getSkillScores().values()) {
            assertEquals(12, skill.getTotal());
            assertEquals(100, skill.getPercentage());
        }
    }

    @Test
    public void rejectsIncompleteTestsAndUnansweredItems() {
        List<PlacementQuestion> questions = PlacementQuestionBank.getQuestions();
        assertThrows(IllegalArgumentException.class,
                () -> PlacementScoring.score(questions, new int[59]));
        int[] answers = allCorrect(questions);
        answers[20] = -1;
        assertThrows(IllegalArgumentException.class,
                () -> PlacementScoring.score(questions, answers));
    }

    private int[] allCorrect(List<PlacementQuestion> questions) {
        int[] answers = new int[questions.size()];
        for (int index = 0; index < answers.length; index++) {
            answers[index] = questions.get(index).getCorrectOption();
        }
        return answers;
    }

    private int wrongAnswer(PlacementQuestion question) {
        return (question.getCorrectOption() + 1) % 4;
    }

    private void makeLevelIncorrect(List<PlacementQuestion> questions, int[] answers,
                                    String level, int incorrectCount) {
        int changed = 0;
        for (int index = 0; index < questions.size() && changed < incorrectCount; index++) {
            if (level.equals(questions.get(index).getLevel())) {
                answers[index] = wrongAnswer(questions.get(index));
                changed++;
            }
        }
    }

    private int levelIndex(String level) {
        return Arrays.asList("A1", "A2", "B1", "B2").indexOf(level);
    }

    private void assertArrayEquals(int[] expected, int[] actual) {
        org.junit.Assert.assertArrayEquals(expected, actual);
    }
}
