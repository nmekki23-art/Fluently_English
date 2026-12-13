package com.miashs.fluentlyenglish.learning;

import com.miashs.fluentlyenglish.data.entity.Vocabulary;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class VocabularyMatcherTest {

    @Test
    public void matchesOnlyCanonicalVocabularyTermsAsWholeWords() {
        Vocabulary tea = vocabulary(1, "tea");
        Vocabulary teacher = vocabulary(2, "teacher");

        List<Vocabulary> matches = VocabularyMatcher.findDisplayed(
                Arrays.asList(tea, teacher),
                "Would you like tea?",
                "The teacher is here."
        );

        assertEquals(Arrays.asList(tea, teacher), matches);
    }

    @Test
    public void doesNotMatchInsideAnotherWordOrDuplicateOneEntry() {
        Vocabulary tea = vocabulary(1, "tea");

        List<Vocabulary> matches = VocabularyMatcher.findDisplayed(
                Arrays.asList(tea), "A teacher is waiting.", "TEA is ready."
        );

        assertEquals(1, matches.size());
        assertEquals(tea, matches.get(0));
    }

    private static Vocabulary vocabulary(int id, String word) {
        return new Vocabulary(id, 1, word, "ترجمة", "en", null, null);
    }
}
