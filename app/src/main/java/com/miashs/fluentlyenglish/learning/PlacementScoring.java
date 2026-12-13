package com.miashs.fluentlyenglish.learning;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PlacementScoring {

    private static final String[] LEVELS = {"A1", "A2", "B1", "B2"};
    private static final int QUESTIONS_REQUIRED_PER_LEVEL = 15;
    private static final int MASTERY_THRESHOLD = 9;
    private static final String[] SKILLS = {
            "Grammar", "Vocabulary", "Reading", "Sentence structure", "Everyday English"
    };

    private PlacementScoring() {
    }

    public static Result score(List<PlacementQuestion> questions, int[] answers) {
        if (questions == null || answers == null || questions.size() != answers.length
                || questions.size() != 60) {
            throw new IllegalArgumentException("Complete all 60 placement questions first.");
        }
        int[] levelTotals = new int[LEVELS.length];
        int[] levelCorrect = new int[LEVELS.length];
        Map<String, Integer> skillTotals = new LinkedHashMap<>();
        Map<String, Integer> skillCorrect = new LinkedHashMap<>();
        for (String skill : SKILLS) {
            skillTotals.put(skill, 0);
            skillCorrect.put(skill, 0);
        }
        int totalCorrect = 0;
        for (int index = 0; index < questions.size(); index++) {
            PlacementQuestion question = questions.get(index);
            int answer = answers[index];
            if (answer < 0 || answer > 3) {
                throw new IllegalArgumentException("Complete all placement questions first.");
            }
            int levelIndex = levelIndex(question.getLevel());
            levelTotals[levelIndex]++;
            skillTotals.put(question.getSkill(), skillTotals.get(question.getSkill()) + 1);
            if (answer == question.getCorrectOption()) {
                totalCorrect++;
                levelCorrect[levelIndex]++;
                skillCorrect.put(question.getSkill(), skillCorrect.get(question.getSkill()) + 1);
            }
        }
        for (int total : levelTotals) {
            if (total != QUESTIONS_REQUIRED_PER_LEVEL) {
                throw new IllegalArgumentException("The placement question bank is incomplete.");
            }
        }
        int attainedLevel = 0;
        for (int index = 0; index < LEVELS.length; index++) {
            if (levelCorrect[index] < MASTERY_THRESHOLD) {
                break;
            }
            attainedLevel = index;
        }
        Map<String, SkillScore> skillScores = new LinkedHashMap<>();
        for (String skill : SKILLS) {
            skillScores.put(skill, new SkillScore(skillCorrect.get(skill), skillTotals.get(skill)));
        }
        return new Result(LEVELS[attainedLevel], totalCorrect, questions.size(),
                levelCorrect, levelTotals, skillScores);
    }

    private static int levelIndex(String level) {
        for (int index = 0; index < LEVELS.length; index++) {
            if (LEVELS[index].equals(level)) {
                return index;
            }
        }
        throw new IllegalArgumentException("Unsupported placement level: " + level);
    }

    public static final class Result {
        private final String level;
        private final int correct;
        private final int total;
        private final int[] correctByLevel;
        private final int[] totalByLevel;
        private final Map<String, SkillScore> skillScores;

        Result(String level, int correct, int total, int[] correctByLevel, int[] totalByLevel,
               Map<String, SkillScore> skillScores) {
            this.level = level;
            this.correct = correct;
            this.total = total;
            this.correctByLevel = correctByLevel.clone();
            this.totalByLevel = totalByLevel.clone();
            this.skillScores = new LinkedHashMap<>(skillScores);
        }

        public String getLevel() {
            return level;
        }

        public int getCorrect() {
            return correct;
        }

        public int getTotal() {
            return total;
        }

        public int getPercentage() {
            return Math.round(correct * 100f / total);
        }

        public int getCorrectForLevel(String level) {
            return correctByLevel[levelIndex(level)];
        }

        public int getTotalForLevel(String level) {
            return totalByLevel[levelIndex(level)];
        }

        public Map<String, SkillScore> getSkillScores() {
            return new LinkedHashMap<>(skillScores);
        }
    }

    public static final class SkillScore {
        private final int correct;
        private final int total;

        SkillScore(int correct, int total) {
            this.correct = correct;
            this.total = total;
        }

        public int getCorrect() {
            return correct;
        }

        public int getTotal() {
            return total;
        }

        public int getPercentage() {
            return Math.round(correct * 100f / total);
        }
    }
}
