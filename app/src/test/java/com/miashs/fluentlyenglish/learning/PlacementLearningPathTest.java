package com.miashs.fluentlyenglish.learning;

import com.miashs.fluentlyenglish.data.entity.Lesson;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class PlacementLearningPathTest {

    @Test
    public void prioritizesLessonsMatchingWeakSkillAndFiltersOtherLevels() {
        Lesson unrelated = lesson(1, "B1", "Travel basics", "Common travel phrases");
        Lesson vocabulary = lesson(2, "B1", "Vocabulary building", "Useful word choices");
        Lesson otherLevel = lesson(3, "A2", "B1 vocabulary", "Vocabulary practice");

        List<Lesson> recommended = PlacementLearningPath.prioritize(
                Arrays.asList(unrelated, vocabulary, otherLevel), "B1", "Vocabulary");

        assertEquals(2, recommended.size());
        assertEquals(vocabulary.getLessonId(), recommended.get(0).getLessonId());
        assertEquals(unrelated.getLessonId(), recommended.get(1).getLessonId());
    }

    private Lesson lesson(int id, String level, String title, String description) {
        return new Lesson(id, null, level, "en", title, description, "", true, 0, 0);
    }
}
