package com.miashs.fluentlyenglish.learning;

import com.miashs.fluentlyenglish.data.entity.Lesson;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class PlacementLearningPath {

    private PlacementLearningPath() {
    }

    public static List<Lesson> prioritize(List<Lesson> lessons, String level, String weakSkill) {
        List<Lesson> matching = new ArrayList<>();
        if (lessons == null) {
            return matching;
        }
        for (Lesson lesson : lessons) {
            if (lesson != null && lesson.isPublished() && level.equals(lesson.getLevel())) {
                matching.add(lesson);
            }
        }
        Collections.sort(matching, (first, second) ->
                Integer.compare(skillRelevance(second, weakSkill), skillRelevance(first, weakSkill)));
        return Collections.unmodifiableList(matching);
    }

    private static int skillRelevance(Lesson lesson, String skill) {
        String text = ((lesson.getTitle() == null ? "" : lesson.getTitle()) + " "
                + (lesson.getDescription() == null ? "" : lesson.getDescription()))
                .toLowerCase(Locale.ROOT);
        String[] keywords;
        switch (skill) {
            case "Grammar":
                keywords = new String[]{"grammar", "verb", "tense", "article", "preposition"};
                break;
            case "Vocabulary":
                keywords = new String[]{"vocabulary", "word", "phrase", "expression"};
                break;
            case "Reading":
                keywords = new String[]{"reading", "read", "comprehension", "text"};
                break;
            case "Sentence structure":
                keywords = new String[]{"sentence", "structure", "word order", "clause"};
                break;
            default:
                keywords = new String[]{"conversation", "everyday", "daily", "greeting", "polite"};
                break;
        }
        int relevance = 0;
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                relevance++;
            }
        }
        return relevance;
    }
}
