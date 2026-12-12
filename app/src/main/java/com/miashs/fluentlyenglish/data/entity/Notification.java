package com.miashs.fluentlyenglish.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "study_notifications",
        foreignKeys = @ForeignKey(
                entity = Learner.class,
                parentColumns = "learnerId",
                childColumns = "learnerId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {
                @Index(value = {"learnerId"}),
                @Index(value = {"learnerId", "scheduledAt", "deliveredAt"})
        }
)
public class Notification {

    @PrimaryKey(autoGenerate = true)
    private int notificationId;

    private int learnerId;
    private String title;
    private String message;
    private long scheduledAt;
    private Long deliveredAt;
    private Long readAt;

    public Notification(int notificationId, int learnerId, String title, String message,
                        long scheduledAt, Long deliveredAt, Long readAt) {
        this.notificationId = notificationId;
        this.learnerId = learnerId;
        this.title = title;
        this.message = message;
        this.scheduledAt = scheduledAt;
        this.deliveredAt = deliveredAt;
        this.readAt = readAt;
    }

    public int getNotificationId() {
        return notificationId;
    }

    public int getLearnerId() {
        return learnerId;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public long getScheduledAt() {
        return scheduledAt;
    }

    public Long getDeliveredAt() {
        return deliveredAt;
    }

    public Long getReadAt() {
        return readAt;
    }
}
