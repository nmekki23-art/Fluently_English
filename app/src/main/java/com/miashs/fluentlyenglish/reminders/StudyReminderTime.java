package com.miashs.fluentlyenglish.reminders;

import java.util.Calendar;

public final class StudyReminderTime {

    private StudyReminderTime() {
    }

    public static long nextOccurrence(long nowMillis, int hour, int minute, int studyDaysMask) {
        if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
            throw new IllegalArgumentException("Reminder time is invalid.");
        }
        if (studyDaysMask <= 0 || (studyDaysMask & ~0x7f) != 0) {
            throw new IllegalArgumentException("Select at least one valid study day.");
        }

        Calendar now = Calendar.getInstance();
        now.setTimeInMillis(nowMillis);
        for (int dayOffset = 0; dayOffset <= 7; dayOffset++) {
            Calendar occurrence = (Calendar) now.clone();
            occurrence.add(Calendar.DAY_OF_YEAR, dayOffset);
            int dayBit = 1 << (occurrence.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY);
            if ((studyDaysMask & dayBit) == 0) {
                continue;
            }
            occurrence.set(Calendar.HOUR_OF_DAY, hour);
            occurrence.set(Calendar.MINUTE, minute);
            occurrence.set(Calendar.SECOND, 0);
            occurrence.set(Calendar.MILLISECOND, 0);
            if (occurrence.getTimeInMillis() > nowMillis) {
                return occurrence.getTimeInMillis();
            }
        }
        throw new IllegalStateException("Could not calculate the next study reminder.");
    }
}
