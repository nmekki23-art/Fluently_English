package com.miashs.fluentlyenglish.data.database;

import android.util.Log;

import com.miashs.fluentlyenglish.data.entity.Exercise;
import com.miashs.fluentlyenglish.data.entity.Lesson;
import com.miashs.fluentlyenglish.data.entity.Quiz;
import com.miashs.fluentlyenglish.data.entity.QuizQuestion;
import com.miashs.fluentlyenglish.data.entity.Vocabulary;
import com.miashs.fluentlyenglish.learning.ExerciseAnswerValidator;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public final class LessonContentSeeder {

    private static final String TAG = "LessonContentSeeder";
    private static final String LANGUAGE_ENGLISH = "en";

    private LessonContentSeeder() {
    }

    public static void seedIfNeeded(AppDatabase database) {
        if (database == null) {
            throw new IllegalArgumentException("Database must not be null.");
        }

        database.runInTransaction(() -> {
            List<SeedLessonId> seededLessons = new ArrayList<>();
            for (SeedLesson seed : lessons()) {
                if (database.deletedSeedLessonDao().wasDeleted(
                        seed.level, LANGUAGE_ENGLISH, seed.title)) {
                    continue;
                }
                Lesson existingLesson = null;
                for (Lesson existing : database.lessonDao()
                        .getByLevelAndLanguage(seed.level, LANGUAGE_ENGLISH)) {
                    if (seed.title.equals(existing.getTitle())) {
                        existingLesson = existing;
                        break;
                    }
                }
                int lessonId;
                if (existingLesson == null) {
                    long insertedId = database.lessonDao().insert(new Lesson(
                            0,
                            null,
                            seed.level,
                            LANGUAGE_ENGLISH,
                            seed.title,
                            seed.description,
                            createContent(seed),
                            true,
                            System.currentTimeMillis(),
                            System.currentTimeMillis()
                    ));
                    if (insertedId <= 0) {
                        throw new IllegalStateException("Could not seed lesson: " + seed.title);
                    }
                    lessonId = (int) insertedId;
                    for (SeedWord word : seed.words) {
                        database.vocabularyDao().insert(new Vocabulary(
                                0,
                                lessonId,
                                word.english,
                                word.arabic,
                                LANGUAGE_ENGLISH,
                                word.pronunciation,
                                word.example
                        ));
                    }
                } else {
                    lessonId = existingLesson.getLessonId();
                }
                seedExercises(database, seed, lessonId);
                seededLessons.add(new SeedLessonId(seed.level, seed.title, lessonId));
            }
            seedQuizzes(database, seededLessons);
        });
        Log.i(TAG, "Built-in lessons, exercises, and quizzes are available.");
    }

    private static void seedExercises(AppDatabase database, SeedLesson seed, int lessonId) {
        List<Exercise> existingExercises = database.exerciseDao().getByLesson(lessonId);
        SeedWord firstWord = seed.words[0];
        SeedWord secondWord = seed.words[1];
        String mcPrompt = "What does “" + firstWord.english + "” mean in Arabic?";
        String trueFalsePrompt = "True or false: “" + secondWord.english
                + "” means “" + secondWord.arabic + "x”.";
        String fillPrompt = "Type the English word for “" + firstWord.arabic + "”.";
        insertExerciseIfMissing(database, existingExercises, new ExerciseSeed(
                ExerciseAnswerValidator.TYPE_MULTIPLE_CHOICE,
                mcPrompt,
                new JSONArray()
                        .put(firstWord.arabic)
                        .put(secondWord.arabic)
                        .put(seed.words[2].arabic)
                        .put("شكرا")
                        .toString(),
                firstWord.arabic,
                "Choose the Arabic meaning shown in the lesson vocabulary.",
                1
        ), lessonId);
        insertExerciseIfMissing(database, existingExercises, new ExerciseSeed(
                ExerciseAnswerValidator.TYPE_TRUE_FALSE,
                trueFalsePrompt,
                new JSONArray().put("True").put("False").toString(),
                "false",
                "The word “" + secondWord.english + "” means “" + secondWord.arabic + "”.",
                2
        ), lessonId);
        insertExerciseIfMissing(database, existingExercises, new ExerciseSeed(
                ExerciseAnswerValidator.TYPE_FILL_BLANK,
                fillPrompt,
                "[]",
                firstWord.english,
                "The English word is “" + firstWord.english + "”.",
                3
        ), lessonId);
    }

    private static void insertExerciseIfMissing(AppDatabase database,
                                                List<Exercise> existingExercises,
                                                ExerciseSeed seed, int lessonId) {
        for (Exercise existing : existingExercises) {
            if (seed.prompt.equals(existing.getPrompt())) {
                return;
            }
        }
        database.exerciseDao().insert(new Exercise(
                0,
                lessonId,
                LANGUAGE_ENGLISH,
                seed.type,
                seed.prompt,
                seed.optionsJson,
                seed.correctAnswer,
                seed.explanation,
                seed.position
        ));
    }

    private static void seedQuizzes(AppDatabase database, List<SeedLessonId> lessons) {
        for (String level : new String[]{"A1", "A2", "B1", "B2"}) {
            SeedLessonId first = null;
            for (SeedLessonId lesson : lessons) {
                if (level.equals(lesson.level)) {
                    first = lesson;
                    break;
                }
            }
            if (first == null) {
                Log.w(TAG, "No available seed lesson for quiz level " + level + ".");
                continue;
            }
            String title = level + " Level Check";
            Quiz existingQuiz = null;
            for (Quiz quiz : database.quizDao().getByLesson(first.lessonId, LANGUAGE_ENGLISH)) {
                if (title.equals(quiz.getTitle())) {
                    existingQuiz = quiz;
                    break;
                }
            }
            if (existingQuiz != null) {
                continue;
            }

            List<Vocabulary> words = new ArrayList<>();
            for (SeedLessonId lesson : lessons) {
                if (level.equals(lesson.level)) {
                    words.addAll(database.vocabularyDao().getByLesson(lesson.lessonId));
                }
            }
            if (words.size() < 4) {
                Log.w(TAG, "Not enough vocabulary to seed quiz " + title + ".");
                continue;
            }
            long quizId = database.quizDao().insert(new Quiz(
                    0, first.lessonId, LANGUAGE_ENGLISH, title, 70));
            if (quizId <= 0) {
                throw new IllegalStateException("Could not seed quiz: " + title);
            }
            for (int position = 0; position < 4; position++) {
                Vocabulary target = words.get(position);
                JSONArray options = new JSONArray();
                int correctOptionIndex = (position + 1) % 4;
                int decoyIndex = (position + 1) % words.size();
                for (int option = 0; option < 4; option++) {
                    if (option == correctOptionIndex) {
                        options.put(target.getWord());
                    } else {
                        Vocabulary decoy = words.get(decoyIndex);
                        while (decoy.getVocabularyId() == target.getVocabularyId()) {
                            decoyIndex = (decoyIndex + 1) % words.size();
                            decoy = words.get(decoyIndex);
                        }
                        options.put(decoy.getWord());
                        decoyIndex = (decoyIndex + 1) % words.size();
                    }
                }
                database.quizQuestionDao().insert(new QuizQuestion(
                        0,
                        (int) quizId,
                        "Which English word means “" + target.getTranslation() + "”?",
                        options.toString(),
                        correctOptionIndex,
                        "“" + target.getWord() + "” means “" + target.getTranslation() + "”.",
                        position
                ));
            }
        }
    }

    private static String createContent(SeedLesson seed) {
        try {
            JSONObject content = new JSONObject();
            content.put("explanation", seed.explanation);
            JSONArray examples = new JSONArray();
            for (SeedExample example : seed.examples) {
                JSONObject item = new JSONObject();
                item.put("english", example.english);
                item.put("arabic", example.arabic);
                examples.put(item);
            }
            content.put("examples", examples);
            return content.toString();
        } catch (JSONException exception) {
            throw new IllegalStateException("Could not create lesson content.", exception);
        }
    }

    private static List<SeedLesson> lessons() {
        List<SeedLesson> result = new ArrayList<>();
        result.add(new SeedLesson("A1", "Greetings and introductions",
                "Learn friendly greetings and how to introduce yourself.",
                "Use a greeting to begin a conversation. Say “I’m” or “My name is” to tell someone your name.",
                words(word("Hello", "مرحبا", "marhaban", "Hello, Sara!", "مرحبا يا سارة!"),
                        word("name", "اسم", "ism", "My name is Omar.", "اسمي عمر."),
                        word("Nice to meet you", "سعيد بلقائك", "saeed biliqaaik",
                                "Nice to meet you, Ali.",
                                "سعيد بلقائك يا علي.")),
                examples(example("Hello! My name is Lina.", "مرحبا! اسمي لينا."),
                        example("Nice to meet you.", "سعيد بلقائك."))));
        result.add(new SeedLesson("A1", "Everyday questions",
                "Ask and answer simple questions about people and places.",
                "Begin a basic question with “What”, “Where”, or “How”. Keep the question short and listen for the key information.",
                words(word("what", "ماذا", "matha", "What is this?", "ما هذا؟"),
                        word("where", "أين", "ayna", "Where are you from?", "من أين أنت؟"),
                        word("today", "اليوم", "al-yawm", "How are you today?", "كيف حالك اليوم؟")),
                examples(example("Where are you from?", "من أين أنت؟"),
                        example("How are you today?", "كيف حالك اليوم؟"))));

        result.add(new SeedLesson("A2", "At the cafe",
                "Order a drink, ask about the menu, and pay politely.",
                "Use “I’d like…” to make a polite order. Add “please” to sound friendly, and ask “How much is…?” about a price.",
                words(word("menu", "قائمة الطعام", "qaa'imat at-ta'aam",
                                "Could I see the menu?",
                                "هل يمكنني رؤية قائمة الطعام؟"),
                        word("coffee", "قهوة", "qahwa", "A coffee, please.", "قهوة من فضلك."),
                        word("bill", "الفاتورة", "al-fatoora", "Could I have the bill?", "هل يمكنني الحصول على الفاتورة؟")),
                examples(example("I’d like a coffee, please.", "أود قهوة من فضلك."),
                        example("How much is the tea?", "كم سعر الشاي؟"))));
        result.add(new SeedLesson("A2", "Asking for directions",
                "Find your way around town with clear, useful questions.",
                "Start with “Excuse me” to get someone’s attention. Use “How do I get to…?” and listen for direction words such as “left” and “straight”.",
                words(word("left", "يسار", "yasaar", "Turn left at the bank.", "انعطف يسارا عند البنك."),
                        word("straight", "مباشرة", "mubaasharatan",
                                "Go straight ahead.", "اذهب إلى الأمام مباشرة."),
                        word("near", "بالقرب من", "bil-qurb min",
                                "Is the station near here?",
                                "هل المحطة بالقرب من هنا؟")),
                examples(example("Excuse me, how do I get to the station?",
                                "عذرا، كيف أصل إلى المحطة؟"),
                        example("Go straight and turn left.", "اذهب مباشرة ثم انعطف يسارا."))));

        result.add(new SeedLesson("B1", "Sharing experiences",
                "Talk about memorable experiences using the present perfect.",
                "Use “have” or “has” with a past participle to describe an experience without saying exactly when it happened. Use the past simple when you give a finished time.",
                words(word("experience", "تجربة", "tajriba",
                                "It was a great experience.",
                                "كانت تجربة رائعة."),
                        word("recently", "مؤخرا", "mu'akhkharan",
                                "I’ve recently started a new course.",
                                "بدأت مؤخرا دورة جديدة."),
                        word("abroad", "في الخارج", "fil-khaarij",
                                "Have you ever studied abroad?",
                                "هل سبق لك أن درست في الخارج؟")),
                examples(example("I’ve visited Amman twice.", "لقد زرت عمّان مرتين."),
                        example("I visited Amman last summer.", "زرت عمّان الصيف الماضي."))));
        result.add(new SeedLesson("B1", "Workplace communication",
                "Make requests, offer help, and share updates at work.",
                "Use “Could you…?” for a polite request. Use “I’ll…” to offer a quick action, and give a short reason when you need more time.",
                words(word("deadline", "موعد نهائي", "maw'id nihaa'i",
                                "When is the deadline?",
                                "متى الموعد النهائي؟"),
                        word("available", "متاح", "mutaah",
                                "I’m available this afternoon.",
                                "أنا متاح بعد ظهر اليوم."),
                        word("update", "تحديث", "tahdeeth",
                                "I’ll send you an update.",
                                "سأرسل لك تحديثا.")),
                examples(example("Could you review this email?", "هل يمكنك مراجعة هذا البريد؟"),
                        example("I’ll send the update before lunch.",
                                "سأرسل التحديث قبل الغداء."))));

        result.add(new SeedLesson("B2", "Building a clear argument",
                "Organize an opinion and support it with reasons and examples.",
                "State your position clearly, then connect each reason with evidence. Phrases such as “however” and “as a result” help the reader follow your reasoning.",
                words(word("evidence", "دليل", "daleel", "The evidence supports this view.",
                                "يدعم الدليل هذا الرأي."),
                        word("whereas", "بينما", "baynama",
                                "Some prefer trains, whereas others drive.",
                                "يفضل البعض القطارات بينما يقود آخرون."),
                        word("therefore", "لذلك", "lidhalik",
                                "The plan is costly; therefore, we should compare options.",
                                "الخطة مكلفة، لذلك علينا مقارنة الخيارات.")),
                examples(example("Although the change is challenging, it may improve access.",
                                "مع أن التغيير صعب، فقد يحسن إمكانية الوصول."),
                        example("The results were consistent; therefore, we recommend the next trial.",
                                "كانت النتائج متسقة، لذلك نوصي بالتجربة التالية."))));
        result.add(new SeedLesson("B2", "Nuanced conversation",
                "Agree, disagree, and qualify your ideas with tact.",
                "Show that you have considered another point of view before responding. Qualifying phrases like “to some extent” let you express a careful, balanced opinion.",
                words(word("perspective", "وجهة نظر", "wijhat nazar",
                                "I understand your perspective.",
                                "أتفهم وجهة نظرك."),
                        word("to some extent", "إلى حد ما", "ila hadd ma",
                                "I agree to some extent.",
                                "أوافق إلى حد ما."),
                        word("nevertheless", "ومع ذلك", "wa ma'a dhalik",
                                "Nevertheless, we should consider the risks.",
                                "ومع ذلك، ينبغي أن نأخذ المخاطر في الاعتبار.")),
                examples(example("I see what you mean; nevertheless, I have a different concern.",
                                "أفهم قصدك، ومع ذلك لدي تحفظ مختلف."),
                        example("That is true to some extent, but the wider context matters.",
                                "هذا صحيح إلى حد ما، لكن السياق الأوسع مهم."))));
        return result;
    }

    private static SeedWord[] words(SeedWord... words) {
        return words;
    }

    private static SeedWord word(String english, String arabic, String pronunciation,
                                 String exampleEnglish, String exampleArabic) {
        return new SeedWord(english, arabic, pronunciation, exampleEnglish, exampleArabic);
    }

    private static SeedExample example(String english, String arabic) {
        return new SeedExample(english, arabic);
    }

    private static SeedExample[] examples(SeedExample... examples) {
        return examples;
    }

    private static final class ExerciseSeed {
        private final String type;
        private final String prompt;
        private final String optionsJson;
        private final String correctAnswer;
        private final String explanation;
        private final int position;

        private ExerciseSeed(String type, String prompt, String optionsJson,
                             String correctAnswer, String explanation, int position) {
            this.type = type;
            this.prompt = prompt;
            this.optionsJson = optionsJson;
            this.correctAnswer = correctAnswer;
            this.explanation = explanation;
            this.position = position;
        }
    }

    private static final class SeedLessonId {
        private final String level;
        private final String title;
        private final int lessonId;

        private SeedLessonId(String level, String title, int lessonId) {
            this.level = level;
            this.title = title;
            this.lessonId = lessonId;
        }
    }

    private static final class SeedLesson {
        private final String level;
        private final String title;
        private final String description;
        private final String explanation;
        private final SeedWord[] words;
        private final SeedExample[] examples;

        private SeedLesson(String level, String title, String description, String explanation,
                           SeedWord[] words, SeedExample... examples) {
            this.level = level;
            this.title = title;
            this.description = description;
            this.explanation = explanation;
            this.words = words;
            this.examples = examples;
        }
    }

    private static final class SeedWord {
        private final String english;
        private final String arabic;
        private final String pronunciation;
        private final String example;

        private SeedWord(String english, String arabic, String pronunciation,
                         String exampleEnglish, String exampleArabic) {
            this.english = english;
            this.arabic = arabic;
            this.pronunciation = pronunciation;
            this.example = exampleEnglish + "\n" + exampleArabic;
        }
    }

    private static final class SeedExample {
        private final String english;
        private final String arabic;

        private SeedExample(String english, String arabic) {
            this.english = english;
            this.arabic = arabic;
        }
    }
}
