package com.miashs.fluentlyenglish.data.database;

import com.miashs.fluentlyenglish.data.entity.AdvancementTest;
import com.miashs.fluentlyenglish.data.entity.AdvancementTestQuestion;
import com.miashs.fluentlyenglish.learning.LearningProgressionService;

import org.json.JSONArray;

public final class AdvancementTestSeeder {

    private AdvancementTestSeeder() {
    }

    public static void seedIfNeeded(AppDatabase database) {
        if (database == null) {
            throw new IllegalArgumentException("Database must not be null.");
        }
        database.runInTransaction(() -> {
            seedLevel(database, "A1", "A2", new String[][]{
                    {"MULTIPLE_CHOICE", "Choose the correct sentence.", "She is a student.|She are a student.|She am a student.", "She is a student.", "Grammar"},
                    {"TRUE_FALSE", "The plural of “child” is “children.”", "True|False", "True", "Grammar"},
                    {"FILL_BLANK", "Complete: I ___ from Egypt.", "", "am", "Grammar"},
                    {"MULTIPLE_CHOICE", "Which word means the opposite of “early”?", "late|quiet|small", "late", "Vocabulary"},
                    {"TRUE_FALSE", "“There are” is used with plural nouns.", "True|False", "True", "Grammar"},
                    {"FILL_BLANK", "Complete: He ___ breakfast every morning.", "", "eats", "Grammar"},
                    {"MULTIPLE_CHOICE", "Choose the natural request.", "Could you help me, please?|You help me now.|Help you me, please?", "Could you help me, please?", "Everyday English"},
                    {"TRUE_FALSE", "“Yesterday” normally refers to the day before today.", "True|False", "True", "Vocabulary"},
                    {"FILL_BLANK", "Complete: We ___ at home last night.", "", "were", "Grammar"},
                    {"MULTIPLE_CHOICE", "Which sentence describes a regular habit?", "I walk to work every day.|I am walking yesterday.|I walked tomorrow.", "I walk to work every day.", "Grammar"}
            });
            seedLevel(database, "A2", "B1", new String[][]{
                    {"MULTIPLE_CHOICE", "Choose the correct comparative: This bag is ___ than that one.", "lighter|lightest|more light", "lighter", "Grammar"},
                    {"TRUE_FALSE", "“I have visited Rome” uses the present perfect.", "True|False", "True", "Grammar"},
                    {"FILL_BLANK", "Complete: We have lived here ___ 2020.", "", "since", "Grammar"},
                    {"MULTIPLE_CHOICE", "Choose the best word: The train was ___, so we waited.", "delayed|delightful|private", "delayed", "Vocabulary"},
                    {"TRUE_FALSE", "Use “will” to talk about a spontaneous decision.", "True|False", "True", "Grammar"},
                    {"FILL_BLANK", "Complete: If it rains, we ___ at home.", "", "will stay", "Grammar"},
                    {"MULTIPLE_CHOICE", "Choose the polite hotel question.", "Could I have another towel, please?|Give another towel.|I want towel now.", "Could I have another towel, please?", "Everyday English"},
                    {"TRUE_FALSE", "“Although” introduces a contrast.", "True|False", "True", "Reading"},
                    {"FILL_BLANK", "Complete: She is interested ___ photography.", "", "in", "Grammar"},
                    {"MULTIPLE_CHOICE", "Choose the sentence about a past plan that changed.", "We were going to drive, but the car broke down.|We drive tomorrow.|We are driving every day.", "We were going to drive, but the car broke down.", "Grammar"}
            });
            seedLevel(database, "B1", "B2", new String[][]{
                    {"MULTIPLE_CHOICE", "Choose the correct passive form: The report ___ yesterday.", "was published|published|has publish", "was published", "Grammar"},
                    {"TRUE_FALSE", "“Despite the rain, the match continued” expresses contrast.", "True|False", "True", "Reading"},
                    {"FILL_BLANK", "Complete: If I ___ more time, I would learn another language.", "", "had", "Grammar"},
                    {"MULTIPLE_CHOICE", "Which word means “to make something better”?", "improve|avoid|borrow", "improve", "Vocabulary"},
                    {"TRUE_FALSE", "Reported speech often changes the tense when the reporting verb is in the past.", "True|False", "True", "Grammar"},
                    {"FILL_BLANK", "Complete: She asked me where I ___.", "", "lived", "Grammar"},
                    {"MULTIPLE_CHOICE", "Choose a suitable way to disagree politely.", "I see your point, but I think differently.|You are wrong, obviously.|No, never.", "I see your point, but I think differently.", "Everyday English"},
                    {"TRUE_FALSE", "A conclusion should normally introduce an unrelated new argument.", "True|False", "False", "Reading"},
                    {"FILL_BLANK", "Complete: The meeting was cancelled ___ the manager was ill.", "", "because", "Grammar"},
                    {"MULTIPLE_CHOICE", "Choose the sentence describing an unfinished action at a past time.", "I was reading when the phone rang.|I read after it will ring.|I have read when it rang.", "I was reading when the phone rang.", "Grammar"}
            });
            seedLevel(database, "B2", "COMPLETED", new String[][]{
                    {"MULTIPLE_CHOICE", "Choose the correct inversion: Rarely ___ such a thoughtful proposal.", "have we received|we have received|did we received", "have we received", "Grammar"},
                    {"TRUE_FALSE", "“Had I known” can replace “If I had known” in a formal conditional.", "True|False", "True", "Grammar"},
                    {"FILL_BLANK", "Complete: The findings are consistent ___ earlier research.", "", "with", "Grammar"},
                    {"MULTIPLE_CHOICE", "Choose the best meaning of “a compelling argument.”", "A convincing argument|A confusing argument|An unfinished argument", "A convincing argument", "Vocabulary"},
                    {"TRUE_FALSE", "A concession can acknowledge an opposing point before presenting a response.", "True|False", "True", "Reading"},
                    {"FILL_BLANK", "Complete: Were the policy ___, costs would fall.", "", "implemented", "Grammar"},
                    {"MULTIPLE_CHOICE", "Choose the most tactful workplace response.", "I understand the concern; could we consider an alternative?|That idea makes no sense.|Do it my way.", "I understand the concern; could we consider an alternative?", "Everyday English"},
                    {"TRUE_FALSE", "“Not only did she lead the team, but she also trained new staff” uses correct inversion.", "True|False", "True", "Grammar"},
                    {"FILL_BLANK", "Complete: The proposal, ___ was revised last week, is ready.", "", "which", "Grammar"},
                    {"MULTIPLE_CHOICE", "Which phrase most clearly signals a qualified conclusion?", "On balance, the evidence suggests…|This proves everything.|To begin with…", "On balance, the evidence suggests…", "Reading"}
            });
        });
    }

    private static void seedLevel(AppDatabase database, String source, String target,
                                  String[][] questions) {
        AdvancementTest test = database.advancementTestDao().getForLevel(source);
        if (test == null) {
            long testId = database.advancementTestDao().insert(new AdvancementTest(
                    0, source, target, LearningProgressionService.DEFAULT_PASSING_SCORE, true));
            if (testId <= 0) {
                test = database.advancementTestDao().getForLevel(source);
            } else {
                test = new AdvancementTest((int) testId, source, target,
                        LearningProgressionService.DEFAULT_PASSING_SCORE, true);
            }
        }
        if (test == null) {
            throw new IllegalStateException("Could not create the " + source + " test.");
        }
        if (!database.advancementTestQuestionDao().getForTest(test.getId()).isEmpty()) {
            return;
        }
        for (int index = 0; index < questions.length; index++) {
            String[] question = questions[index];
            JSONArray options = new JSONArray();
            if (!question[2].isEmpty()) {
                for (String option : question[2].split("\\|")) {
                    options.put(option);
                }
            }
            database.advancementTestQuestionDao().insert(new AdvancementTestQuestion(
                    0, test.getId(), question[0], question[1], options.toString(),
                    question[3], "Review the relevant " + question[4].toLowerCase()
                    + " concept.", question[4], index + 1));
        }
    }
}
