package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "advancement_tests",
        indices = {@Index(value = {"sourceLevel"}, unique = true)}
)
public class AdvancementTest {

    @PrimaryKey(autoGenerate = true)
    private int id;
    private String sourceLevel;
    private String targetLevel;
    private int passingScore;
    private boolean active;

    public AdvancementTest(int id, String sourceLevel, String targetLevel,
                           int passingScore, boolean active) {
        this.id = id;
        this.sourceLevel = sourceLevel;
        this.targetLevel = targetLevel;
        this.passingScore = passingScore;
        this.active = active;
    }

    public int getId() { return id; }
    public String getSourceLevel() { return sourceLevel; }
    public String getTargetLevel() { return targetLevel; }
    public int getPassingScore() { return passingScore; }
    public boolean isActive() { return active; }
}
