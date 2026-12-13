package com.miashs.fluentlyenglish.learning;

public final class PlacementQuestion {

    private final String level;
    private final String skill;
    private final String prompt;
    private final String[] options;
    private final int correctOption;

    public PlacementQuestion(String level, String skill, String prompt,
                             String[] options, int correctOption) {
        if (options == null || options.length != 4 || correctOption < 0 || correctOption > 3) {
            throw new IllegalArgumentException("A placement question needs four answers.");
        }
        this.level = level;
        this.skill = skill;
        this.prompt = prompt;
        this.options = options.clone();
        this.correctOption = correctOption;
    }

    public String getLevel() {
        return level;
    }

    public String getSkill() {
        return skill;
    }

    public String getPrompt() {
        return prompt;
    }

    public String[] getOptions() {
        return options.clone();
    }

    public int getCorrectOption() {
        return correctOption;
    }
}
