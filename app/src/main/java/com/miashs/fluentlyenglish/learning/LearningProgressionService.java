package com.miashs.fluentlyenglish.learning;

import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.entity.AdvancementTest;
import com.miashs.fluentlyenglish.data.entity.AdvancementTestAttempt;
import com.miashs.fluentlyenglish.data.entity.AdvancementTestQuestion;
import com.miashs.fluentlyenglish.data.entity.Learner;
import com.miashs.fluentlyenglish.data.entity.LearnerLevelHistory;
import com.miashs.fluentlyenglish.data.entity.LearnerLevelProgress;
import com.miashs.fluentlyenglish.data.entity.LearnerPerformanceHistory;
import com.miashs.fluentlyenglish.data.entity.Lesson;
import com.miashs.fluentlyenglish.data.entity.LessonProgress;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.List;
import java.util.Locale;

public final class LearningProgressionService {

    public static final String CHANGE_INITIAL_PLACEMENT = "INITIAL_PLACEMENT";
    public static final String CHANGE_PROMOTION = "PROMOTION";
    public static final String CHANGE_REASSESSMENT = "REASSESSMENT";
    public static final int DEFAULT_PASSING_SCORE = 80;

    private static final String[] LEVELS = {"A1", "A2", "B1", "B2"};

    private LearningProgressionService() {
    }

    public static LearnerLevelProgress refreshLevelProgress(AppDatabase database, int learnerId,
                                                              String level) {
        return database.runInTransaction(() -> refreshLevelProgressInTransaction(
                database, learnerId, level));
    }

    private static LearnerLevelProgress refreshLevelProgressInTransaction(
            AppDatabase database, int learnerId, String level) {
        requireLevel(level);
        List<Lesson> lessons = database.lessonDao().getPublished(level, "en");
        List<LessonProgress> learnerProgress =
                database.lessonProgressDao().getByLearner(learnerId);
        int completed = 0;
        long startedAt = System.currentTimeMillis();
        long latestCompletion = 0;
        for (LessonProgress progress : learnerProgress) {
            for (Lesson lesson : lessons) {
                if (lesson.getLessonId() == progress.getLessonId()) {
                    startedAt = Math.min(startedAt, progress.getLastViewedAt());
                    if (progress.isCompleted()) {
                        completed++;
                        if (progress.getCompletedAt() != null) {
                            latestCompletion = Math.max(latestCompletion,
                                    progress.getCompletedAt());
                        }
                    }
                    break;
                }
            }
        }
        LearnerLevelProgress existing = database.learnerLevelProgressDao()
                .getForLearnerAndLevel(learnerId, level);
        int total = lessons.size();
        int percentage = total == 0 ? 0 : Math.round(completed * 100f / total);
        boolean unlocked = total > 0 && completed >= total;
        boolean passed = existing != null && existing.isAdvancementTestPassed();
        String status = "B2".equals(level) && passed ? LearnerLevelProgress.STATUS_COMPLETED
                : passed ? LearnerLevelProgress.STATUS_COMPLETED
                : unlocked ? LearnerLevelProgress.STATUS_READY
                : LearnerLevelProgress.STATUS_ACTIVE;
        LearnerLevelProgress updated = new LearnerLevelProgress(
                existing == null ? 0 : existing.getId(),
                learnerId,
                level,
                total,
                completed,
                percentage,
                unlocked,
                passed,
                existing == null ? 0 : existing.getBestAdvancementScore(),
                existing == null ? startedAt : Math.min(existing.getStartedAt(), startedAt),
                passed && existing != null
                        ? existing.getCompletedAt()
                        : passed && latestCompletion > 0 ? latestCompletion : null,
                status
        );
        if (existing == null) {
            database.learnerLevelProgressDao().insertIfMissing(updated);
            return database.learnerLevelProgressDao().getForLearnerAndLevel(learnerId, level);
        }
        database.learnerLevelProgressDao().update(updated);
        return updated;
    }

    public static void recordInitialPlacement(AppDatabase database, int learnerId, String level,
                                              int attemptId, int score) {
        requireLevel(level);
        database.runInTransaction(() -> {
            Learner learner = database.learnerDao().getById(learnerId);
            if (learner == null) {
                throw new IllegalStateException("Learner account no longer exists.");
            }
            if (!Learner.LEVEL_UNASSESSED.equals(learner.getLevel())) {
                return;
            }
            updateLearnerLevel(database, learner, level);
            long now = System.currentTimeMillis();
            database.learnerLevelHistoryDao().insert(new LearnerLevelHistory(
                    0, learnerId, null, level, CHANGE_INITIAL_PLACEMENT,
                    attemptId, score, now));
            refreshLevelProgressInTransaction(database, learnerId, level);
            database.learnerPerformanceHistoryDao().insert(new LearnerPerformanceHistory(
                    0, learnerId, level, "PLACEMENT_TEST", attemptId, score, "OVERALL", now));
        });
    }

    public static boolean shouldOfferReassessment(List<LearnerPerformanceHistory> history) {
        if (history == null || history.size() < 3) {
            return false;
        }
        return history.get(0).getScore() < 50
                && history.get(1).getScore() < 50
                && history.get(2).getScore() < 50;
    }

    public static void recordReassessment(AppDatabase database, int learnerId, String suggestedLevel,
                                          int attemptId, int score, boolean applyLevelChange) {
        requireLevel(suggestedLevel);
        if (score < 0 || score > 100) {
            throw new IllegalArgumentException("The reassessment score is invalid.");
        }
        database.runInTransaction(() -> {
            Learner learner = database.learnerDao().getById(learnerId);
            if (learner == null || !isLevel(learner.getLevel())) {
                throw new IllegalStateException("A reassessment requires an assigned level.");
            }
            List<LearnerPerformanceHistory> recent = database.learnerPerformanceHistoryDao()
                    .getRecentForLevel(learnerId, learner.getLevel(), 3);
            if (!shouldOfferReassessment(recent)) {
                throw new IllegalStateException("Recent performance does not require reassessment.");
            }
            String selectedLevel = applyLevelChange ? suggestedLevel : learner.getLevel();
            long now = System.currentTimeMillis();
            database.learnerLevelHistoryDao().insert(new LearnerLevelHistory(
                    0, learnerId, learner.getLevel(), selectedLevel, CHANGE_REASSESSMENT,
                    attemptId, score, now));
            database.learnerPerformanceHistoryDao().insert(new LearnerPerformanceHistory(
                    0, learnerId, learner.getLevel(), "REASSESSMENT",
                    attemptId, score, "OVERALL", now));
            if (applyLevelChange && !learner.getLevel().equals(selectedLevel)) {
                updateLearnerLevel(database, learner, selectedLevel);
                refreshLevelProgressInTransaction(database, learnerId, selectedLevel);
            }
        });
    }

    public static int score(List<AdvancementTestQuestion> questions, List<String> answers) {
        int correct = countCorrect(questions, answers);
        return Math.round(correct * 100f / questions.size());
    }

    private static int countCorrect(List<AdvancementTestQuestion> questions,
                                    List<String> answers) {
        if (questions == null || answers == null || questions.isEmpty()
                || questions.size() != answers.size()) {
            throw new IllegalArgumentException("Answer every advancement test question.");
        }
        int correct = 0;
        for (int index = 0; index < questions.size(); index++) {
            String answer = answers.get(index);
            if (answer == null || answer.trim().isEmpty()) {
                throw new IllegalArgumentException("Answer every advancement test question.");
            }
            if (normalize(answer).equals(normalize(questions.get(index).getCorrectAnswer()))) {
                correct++;
            }
        }
        return correct;
    }

    public static AttemptResult recordAdvancementAttempt(AppDatabase database, int learnerId,
                                                           int testId,
                                                           List<AdvancementTestQuestion> questions,
                                                           List<String> answers) {
        final int correctAnswers = countCorrect(questions, answers);
        final int score = Math.round(correctAnswers * 100f / questions.size());
        final String answerJson;
        try {
            answerJson = toJson(answers);
        } catch (JSONException exception) {
            throw new IllegalArgumentException("Could not encode advancement answers.", exception);
        }
        return database.runInTransaction(() -> {
            Learner learner = database.learnerDao().getById(learnerId);
            AdvancementTest test = database.advancementTestDao().getForLevel(
                    learner == null ? "" : learner.getLevel());
            if (learner == null || test == null || test.getId() != testId || !test.isActive()) {
                throw new IllegalStateException("The advancement test is not available.");
            }
            LearnerLevelProgress progress = refreshLevelProgressInTransaction(
                    database, learnerId, test.getSourceLevel());
            if (!progress.isAdvancementTestUnlocked()) {
                throw new IllegalStateException("Complete every required lesson first.");
            }
            if (database.advancementTestAttemptDao().countPassed(learnerId, testId) > 0) {
                throw new IllegalStateException("This level has already been passed.");
            }

            boolean passed = score >= test.getPassingScore();
            long now = System.currentTimeMillis();
            long attemptId = database.advancementTestAttemptDao().insert(
                    new AdvancementTestAttempt(0, learnerId, testId, score,
                            questions.size(), correctAnswers, passed, answerJson, now));
            database.learnerPerformanceHistoryDao().insert(
                    new LearnerPerformanceHistory(0, learnerId, test.getSourceLevel(),
                            "ADVANCEMENT_TEST", (int) attemptId, score, "OVERALL", now));
            int bestScore = Math.max(progress.getBestAdvancementScore(), score);
            LearnerLevelProgress completedProgress = new LearnerLevelProgress(
                    progress.getId(), learnerId, test.getSourceLevel(),
                    progress.getTotalRequiredLessons(), progress.getCompletedLessons(),
                    progress.getCompletionPercentage(), true, passed, bestScore,
                    progress.getStartedAt(), passed ? now : progress.getCompletedAt(),
                    passed ? LearnerLevelProgress.STATUS_COMPLETED
                            : LearnerLevelProgress.STATUS_READY);
            database.learnerLevelProgressDao().update(completedProgress);

            String nextLevel = nextLevel(test.getSourceLevel());
            if (!nextLevel.equals(test.getTargetLevel())) {
                throw new IllegalStateException("Advancement test level transition is invalid.");
            }
            if (passed) {
                database.learnerLevelHistoryDao().insert(new LearnerLevelHistory(
                        0, learnerId, test.getSourceLevel(), nextLevel, CHANGE_PROMOTION,
                        (int) attemptId, score, now));
                if (!"COMPLETED".equals(nextLevel)) {
                    updateLearnerLevel(database, learner, nextLevel);
                    refreshLevelProgressInTransaction(database, learnerId, nextLevel);
                }
            }
            return new AttemptResult((int) attemptId, score, passed,
                    "COMPLETED".equals(nextLevel) ? null : nextLevel,
                    "COMPLETED".equals(nextLevel) && passed);
        });
    }

    public static String nextLevel(String level) {
        for (int index = 0; index < LEVELS.length; index++) {
            if (LEVELS[index].equals(level)) {
                return index == LEVELS.length - 1 ? "COMPLETED" : LEVELS[index + 1];
            }
        }
        throw new IllegalArgumentException("Unsupported CEFR level: " + level);
    }

    public static String performanceFeedback(List<LearnerPerformanceHistory> history) {
        if (history == null || history.isEmpty()) {
            return "STABLE";
        }
        int count = Math.min(3, history.size());
        int recentTotal = 0;
        int previousTotal = 0;
        for (int index = 0; index < count; index++) {
            recentTotal += history.get(index).getScore();
        }
        if (count < 3) {
            return recentTotal / count >= 80 ? "STRONG" : "STABLE";
        }
        for (int index = 3; index < Math.min(6, history.size()); index++) {
            previousTotal += history.get(index).getScore();
        }
        int recentAverage = recentTotal / 3;
        if (recentAverage < 50) {
            return "REVISION";
        }
        if (history.size() >= 6 && recentAverage - previousTotal / 3 >= 10) {
            return "IMPROVING";
        }
        return recentAverage >= 80 ? "STRONG" : "STABLE";
    }

    private static void updateLearnerLevel(AppDatabase database, Learner learner, String level) {
        database.learnerDao().update(new Learner(
                learner.getLearnerId(), learner.getName(), learner.getAge(), level,
                learner.getEmail(), learner.getPasswordHash(), learner.getPasswordSalt(),
                learner.getRole(), learner.getPreferredLanguage(), learner.getCreatedAt()));
    }

    private static String toJson(List<String> answers) throws JSONException {
        JSONArray json = new JSONArray();
        for (String answer : answers) {
            json.put(answer);
        }
        return json.toString();
    }

    private static String normalize(String value) {
        return value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private static void requireLevel(String level) {
        if (isLevel(level)) {
            return;
        }
        throw new IllegalArgumentException("Unsupported CEFR level: " + level);
    }

    private static boolean isLevel(String level) {
        for (String supported : LEVELS) {
            if (supported.equals(level)) {
                return true;
            }
        }
        return false;
    }

    public static final class AttemptResult {
        private final int attemptId;
        private final int score;
        private final boolean passed;
        private final String nextLevel;
        private final boolean finalLevelCompleted;

        private AttemptResult(int attemptId, int score, boolean passed, String nextLevel,
                              boolean finalLevelCompleted) {
            this.attemptId = attemptId;
            this.score = score;
            this.passed = passed;
            this.nextLevel = nextLevel;
            this.finalLevelCompleted = finalLevelCompleted;
        }

        public int getAttemptId() { return attemptId; }
        public int getScore() { return score; }
        public boolean isPassed() { return passed; }
        public String getNextLevel() { return nextLevel; }
        public boolean isFinalLevelCompleted() { return finalLevelCompleted; }
    }
}
