package com.miashs.fluentlyenglish.learning;

import com.miashs.fluentlyenglish.data.entity.Vocabulary;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class LessonEditorCodec {

    private LessonEditorCodec() {
    }

    public static String formatExamples(String content) {
        try {
            JSONArray examples = new JSONObject(content == null ? "{}" : content)
                    .optJSONArray("examples");
            if (examples == null) {
                return "";
            }
            StringBuilder result = new StringBuilder();
            for (int index = 0; index < examples.length(); index++) {
                JSONObject example = examples.optJSONObject(index);
                if (example == null) {
                    continue;
                }
                if (result.length() > 0) {
                    result.append('\n');
                }
                result.append(example.optString("english"))
                        .append(" | ")
                        .append(example.optString("arabic"));
            }
            return result.toString();
        } catch (JSONException exception) {
            return "";
        }
    }

    public static String formatVocabulary(List<Vocabulary> words) {
        StringBuilder result = new StringBuilder();
        for (Vocabulary word : words) {
            if (result.length() > 0) {
                result.append('\n');
            }
            result.append(word.getWord()).append(" | ").append(word.getTranslation());
            appendField(result, word.getPronunciation());
            appendField(result, word.getExample());
        }
        return result.toString();
    }

    public static String createContent(String explanation, String examplesText) {
        if (explanation == null || explanation.trim().isEmpty()) {
            throw new IllegalArgumentException("An explanation is required.");
        }
        JSONObject content = new JSONObject();
        JSONArray examples = new JSONArray();
        for (String line : nonEmptyLines(examplesText)) {
            String[] fields = line.split("\\|", -1);
            if (fields.length != 2 || fields[0].trim().isEmpty()
                    || fields[1].trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "Each example needs English text and an Arabic translation.");
            }
            try {
                JSONObject example = new JSONObject();
                example.put("english", fields[0].trim());
                example.put("arabic", fields[1].trim());
                examples.put(example);
            } catch (JSONException exception) {
                throw new IllegalStateException("Could not encode lesson examples.", exception);
            }
        }
        try {
            content.put("explanation", explanation.trim());
            content.put("examples", examples);
            return content.toString();
        } catch (JSONException exception) {
            throw new IllegalStateException("Could not encode lesson content.", exception);
        }
    }

    public static List<VocabularyEntry> parseVocabulary(String vocabularyText) {
        List<VocabularyEntry> entries = new ArrayList<>();
        Set<String> normalizedWords = new HashSet<>();
        for (String line : nonEmptyLines(vocabularyText)) {
            String[] fields = line.split("\\|", -1);
            if (fields.length < 2 || fields.length > 4
                    || fields[0].trim().isEmpty() || fields[1].trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "Each vocabulary line needs a word, translation, pronunciation, and example.");
            }
            String key = fields[0].trim().toLowerCase(Locale.ROOT);
            if (!normalizedWords.add(key)) {
                throw new IllegalArgumentException("Vocabulary words must be unique.");
            }
            entries.add(new VocabularyEntry(
                    fields[0].trim(),
                    fields[1].trim(),
                    field(fields, 2),
                    field(fields, 3)
            ));
        }
        return entries;
    }

    private static List<String> nonEmptyLines(String text) {
        List<String> lines = new ArrayList<>();
        if (text == null) {
            return lines;
        }
        for (String line : text.split("\\r?\\n")) {
            if (!line.trim().isEmpty()) {
                lines.add(line.trim());
            }
        }
        return lines;
    }

    private static String field(String[] fields, int index) {
        return fields.length > index ? fields[index].trim() : "";
    }

    private static void appendField(StringBuilder builder, String value) {
        builder.append(" | ");
        if (value != null) {
            builder.append(value);
        }
    }

    public static final class VocabularyEntry {
        private final String word;
        private final String translation;
        private final String pronunciation;
        private final String example;

        private VocabularyEntry(String word, String translation,
                                String pronunciation, String example) {
            this.word = word;
            this.translation = translation;
            this.pronunciation = pronunciation;
            this.example = example;
        }

        public String getWord() {
            return word;
        }

        public String getTranslation() {
            return translation;
        }

        public String getPronunciation() {
            return pronunciation;
        }

        public String getExample() {
            return example;
        }
    }
}
