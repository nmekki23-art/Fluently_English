package com.miashs.fluentlyenglish.learning;

import com.miashs.fluentlyenglish.data.entity.Vocabulary;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class VocabularyMatcher {

    private VocabularyMatcher() {
    }

    public static List<Vocabulary> findDisplayed(List<Vocabulary> vocabulary, String... content) {
        List<Vocabulary> matches = new ArrayList<>();
        if (vocabulary == null || content == null) {
            return matches;
        }
        for (Vocabulary entry : vocabulary) {
            if (entry == null || entry.getWord() == null || entry.getWord().trim().isEmpty()) {
                continue;
            }
            String word = entry.getWord().trim();
            Pattern pattern = Pattern.compile(
                    "(?iu)(?<![\\p{L}\\p{N}'])" + Pattern.quote(word)
                            + "(?![\\p{L}\\p{N}'])"
            );
            for (String text : content) {
                if (text != null && pattern.matcher(text).find()) {
                    matches.add(entry);
                    break;
                }
            }
        }
        return matches;
    }
}
