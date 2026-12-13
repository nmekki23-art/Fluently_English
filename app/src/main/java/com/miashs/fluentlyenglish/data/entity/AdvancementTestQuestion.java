package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "advancement_test_questions",
        foreignKeys = @ForeignKey(
                entity = AdvancementTest.class,
                parentColumns = "id",
                childColumns = "advancementTestId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index(value = {"advancementTestId", "position"}, unique = true)}
)
public class AdvancementTestQuestion {

    public static final String TYPE_MULTIPLE_CHOICE = "MULTIPLE_CHOICE";
    public static final String TYPE_TRUE_FALSE = "TRUE_FALSE";
    public static final String TYPE_FILL_BLANK = "FILL_BLANK";

    @PrimaryKey(autoGenerate = true)
    private int id;
    private int advancementTestId;
    private String questionType;
    private String prompt;
    private String optionsJson;
    private String correctAnswer;
    private String explanation;
    private String skillCategory;
    private int position;

    public AdvancementTestQuestion(int id, int advancementTestId, String questionType,
                                   String prompt, String optionsJson, String correctAnswer,
                                   String explanation, String skillCategory, int position) {
        this.id = id;
        this.advancementTestId = advancementTestId;
        this.questionType = questionType;
        this.prompt = prompt;
        this.optionsJson = optionsJson;
        this.correctAnswer = correctAnswer;
        this.explanation = explanation;
        this.skillCategory = skillCategory;
        this.position = position;
    }

    public int getId() { return id; }
    public int getAdvancementTestId() { return advancementTestId; }
    public String getQuestionType() { return questionType; }
    public String getPrompt() { return prompt; }
    public String getOptionsJson() { return optionsJson; }
    public String getCorrectAnswer() { return correctAnswer; }
    public String getExplanation() { return explanation; }
    public String getSkillCategory() { return skillCategory; }
    public int getPosition() { return position; }
}
