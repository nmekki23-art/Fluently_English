package com.miashs.fluentlyenglish.learning;

import com.miashs.fluentlyenglish.data.entity.Exercise;
import com.miashs.fluentlyenglish.data.entity.ExerciseAttempt;
import com.miashs.fluentlyenglish.data.entity.Lesson;
import com.miashs.fluentlyenglish.data.entity.LessonProgress;
import com.miashs.fluentlyenglish.data.entity.Quiz;
import com.miashs.fluentlyenglish.data.entity.QuizAttempt;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class LearningProgressSummary {

    public static final String ACTIVITY_LESSON_COMPLETED = "lesson_completed";
    public static final String ACTIVITY_LESSON_OPENED = "lesson_opened";
    public static final String ACTIVITY_EXERCISE_ANSWERED = "exercise_answered";
    public static final String ACTIVITY_QUIZ_COMPLETED = "quiz_completed";

    private static final String[] LEVELS = {"A1", "A2", "B1", "B2"};
    private static final int RECENT_ACTIVITY_LIMIT = 5;

    private final int completedLessons;
    private final int totalLessons;
    private final int completedExercises;
    private final int quizAttempts;
    private final int averageQuizScore;
    private final Map<String, LevelProgress> levelProgress;
    private final List<RecentActivity> recentActivities;

    private LearningProgressSummary(int completedLessons, int totalLessons,
                                    int completedExercises, int quizAttempts,
                                    int averageQuizScore,
                                    Map<String, LevelProgress> levelProgress,
                                    List<RecentActivity> recentActivities) {
        this.completedLessons = completedLessons;
        this.totalLessons = totalLessons;
        this.completedExercises = completedExercises;
        this.quizAttempts = quizAttempts;
        this.averageQuizScore = averageQuizScore;
        this.levelProgress = Collections.unmodifiableMap(levelProgress);
        this.recentActivities = Collections.unmodifiableList(recentActivities);
    }

    public static LearningProgressSummary calculate(
            List<Lesson> lessons,
            List<LessonProgress> lessonProgress,
            List<Exercise> exercises,
            List<ExerciseAttempt> exerciseAttempts,
            List<Quiz> quizzes,
            List<QuizAttempt> quizAttempts) {
        Map<Integer, Lesson> lessonsById = new HashMap<>();
        Map<String, Integer> totalByLevel = emptyLevelCounts();
        Map<String, Integer> completedByLevel = emptyLevelCounts();
        for (Lesson lesson : lessons) {
            lessonsById.put(lesson.getLessonId(), lesson);
            totalByLevel.put(lesson.getLevel(), totalByLevel.getOrDefault(lesson.getLevel(), 0) + 1);
        }

        Set<Integer> completedLessonIds = new HashSet<>();
        for (LessonProgress progress : lessonProgress) {
            if (progress.isCompleted() && lessonsById.containsKey(progress.getLessonId())) {
                completedLessonIds.add(progress.getLessonId());
            }
        }
        for (Integer lessonId : completedLessonIds) {
            String level = lessonsById.get(lessonId).getLevel();
            completedByLevel.put(level, completedByLevel.getOrDefault(level, 0) + 1);
        }

        Map<Integer, Exercise> exercisesById = new HashMap<>();
        for (Exercise exercise : exercises) {
            exercisesById.put(exercise.getExerciseId(), exercise);
        }
        Map<Integer, Quiz> quizzesById = new HashMap<>();
        for (Quiz quiz : quizzes) {
            quizzesById.put(quiz.getQuizId(), quiz);
        }

        long scoreTotal = 0;
        for (QuizAttempt attempt : quizAttempts) {
            scoreTotal += attempt.getScore();
        }
        int averageScore = quizAttempts.isEmpty() ? 0
                : Math.round((float) scoreTotal / quizAttempts.size());

        List<RecentActivity> activities = new ArrayList<>();
        for (LessonProgress progress : lessonProgress) {
            Lesson lesson = lessonsById.get(progress.getLessonId());
            if (lesson != null && progress.getLastViewedAt() > 0) {
                activities.add(new RecentActivity(
                        progress.isCompleted() ? ACTIVITY_LESSON_COMPLETED
                                : ACTIVITY_LESSON_OPENED,
                        lesson.getTitle(),
                        progress.isCompleted() && progress.getCompletedAt() != null
                                ? progress.getCompletedAt() : progress.getLastViewedAt()));
            }
        }
        for (ExerciseAttempt attempt : exerciseAttempts) {
            Exercise exercise = exercisesById.get(attempt.getExerciseId());
            Lesson lesson = exercise == null ? null : lessonsById.get(exercise.getLessonId());
            if (lesson != null) {
                activities.add(new RecentActivity(
                        ACTIVITY_EXERCISE_ANSWERED, lesson.getTitle(),
                        attempt.getCompletedAt()));
            }
        }
        for (QuizAttempt attempt : quizAttempts) {
            Quiz quiz = quizzesById.get(attempt.getQuizId());
            if (quiz != null) {
                activities.add(new RecentActivity(
                        ACTIVITY_QUIZ_COMPLETED, quiz.getTitle(), attempt.getCompletedAt()));
            }
        }
        activities.sort(Comparator.comparingLong(RecentActivity::getTimestamp).reversed());
        if (activities.size() > RECENT_ACTIVITY_LIMIT) {
            activities = new ArrayList<>(activities.subList(0, RECENT_ACTIVITY_LIMIT));
        }

        Map<String, LevelProgress> levels = new HashMap<>();
        for (String level : LEVELS) {
            levels.put(level, new LevelProgress(completedByLevel.get(level),
                    totalByLevel.get(level)));
        }
        return new LearningProgressSummary(completedLessonIds.size(), lessons.size(),
                exerciseAttempts.size(), quizAttempts.size(), averageScore, levels, activities);
    }

    private static Map<String, Integer> emptyLevelCounts() {
        Map<String, Integer> counts = new HashMap<>();
        for (String level : LEVELS) {
            counts.put(level, 0);
        }
        return counts;
    }

    public int getCompletedLessons() {
        return completedLessons;
    }

    public int getTotalLessons() {
        return totalLessons;
    }

    public int getRemainingLessons() {
        return Math.max(0, totalLessons - completedLessons);
    }

    public int getOverallPercentage() {
        return totalLessons == 0 ? 0 : Math.round(completedLessons * 100f / totalLessons);
    }

    public int getCompletedExercises() {
        return completedExercises;
    }

    public int getQuizAttempts() {
        return quizAttempts;
    }

    public int getAverageQuizScore() {
        return averageQuizScore;
    }

    public boolean hasQuizScores() {
        return quizAttempts > 0;
    }

    public LevelProgress getLevelProgress(String level) {
        return levelProgress.get(level);
    }

    public List<RecentActivity> getRecentActivities() {
        return recentActivities;
    }

    public static final class LevelProgress {
        private final int completed;
        private final int total;

        private LevelProgress(int completed, int total) {
            this.completed = completed;
            this.total = total;
        }

        public int getCompleted() {
            return completed;
        }

        public int getTotal() {
            return total;
        }

        public int getRemaining() {
            return Math.max(0, total - completed);
        }

        public int getPercentage() {
            return total == 0 ? 0 : Math.round(completed * 100f / total);
        }
    }

    public static final class RecentActivity {
        private final String type;
        private final String title;
        private final long timestamp;

        private RecentActivity(String type, String title, long timestamp) {
            this.type = type;
            this.title = title;
            this.timestamp = timestamp;
        }

        public String getType() {
            return type;
        }

        public String getTitle() {
            return title;
        }

        public long getTimestamp() {
            return timestamp;
        }
    }
}
