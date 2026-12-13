package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "learners",
        indices = {
                @Index(value = {"email"}, unique = true),
                @Index(value = {"role"})
        }
)
public class Learner {

    public static final String ROLE_LEARNER = "LEARNER";
    public static final String ROLE_TEACHER = "TEACHER";
    public static final String ROLE_MANAGER = "MANAGER";
    public static final String LEVEL_UNASSESSED = "UNASSESSED";

    @PrimaryKey(autoGenerate = true)
    private int learnerId;

    private String name;
    private int age;
    private String level;
    private String email;
    private String passwordHash;
    private String passwordSalt;
    private String role;
    private String preferredLanguage;
    private long createdAt;

    public Learner(int learnerId, String name, int age, String level, String email,
                   String passwordHash, String passwordSalt, String role,
                   String preferredLanguage, long createdAt) {
        this.learnerId = learnerId;
        this.name = name;
        this.age = age;
        this.level = level;
        this.email = email;
        this.passwordHash = passwordHash;
        this.passwordSalt = passwordSalt;
        this.role = role;
        this.preferredLanguage = preferredLanguage;
        this.createdAt = createdAt;
    }

    public int getLearnerId() {
        return learnerId;
    }

    public String getName() {
        return name;
    }

    public int getAge() {
        return age;
    }

    public String getLevel() {
        return level;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getPasswordSalt() {
        return passwordSalt;
    }

    public String getRole() {
        return role;
    }

    public String getPreferredLanguage() {
        return preferredLanguage;
    }

    public long getCreatedAt() {
        return createdAt;
    }
}
