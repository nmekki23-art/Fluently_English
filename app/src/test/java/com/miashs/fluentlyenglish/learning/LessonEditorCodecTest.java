package com.miashs.fluentlyenglish.learning;

import com.miashs.fluentlyenglish.data.entity.Vocabulary;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class LessonEditorCodecTest {

    @Test
    public void parsesVocabularyAndRejectsDuplicateOrInvalidEntries() {
        List<LessonEditorCodec.VocabularyEntry> entries =
                LessonEditorCodec.parseVocabulary("hello | مرحبًا | ha-lo | Hello!");
        assertEquals(1, entries.size());
        assertEquals("hello", entries.get(0).getWord());
        assertEquals("مرحبًا", entries.get(0).getTranslation());
        assertEquals("ha-lo", entries.get(0).getPronunciation());
        assertEquals("Hello!", entries.get(0).getExample());

        assertThrows(IllegalArgumentException.class, () ->
                LessonEditorCodec.parseVocabulary("word | كلمة\nWORD | لفظ"));
        assertThrows(IllegalArgumentException.class, () ->
                LessonEditorCodec.parseVocabulary("missing translation"));
    }

    @Test
    public void formatsExistingVocabularyForEditForm() {
        String formatted = LessonEditorCodec.formatVocabulary(Arrays.asList(
                new Vocabulary(1, 4, "hello", "مرحبا", "en", "heh-low", "Hello there."),
                new Vocabulary(2, 4, "thanks", "شكرا", "en", "", "")));

        assertEquals("hello | مرحبا | heh-low | Hello there.\n"
                + "thanks | شكرا |  | ", formatted);
    }
}
