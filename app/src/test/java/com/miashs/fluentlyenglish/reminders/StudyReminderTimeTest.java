package com.miashs.fluentlyenglish.reminders;

import org.junit.Test;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class StudyReminderTimeTest {

    @Test
    public void selectsNextConfiguredDayAndTime() {
        Calendar now = calendar(2025, Calendar.JANUARY, 6, 19, 15);
        int tuesdayMask = 1 << (Calendar.TUESDAY - Calendar.SUNDAY);
        Calendar expected = calendar(2025, Calendar.JANUARY, 7, 8, 30);

        assertEquals(expected.getTimeInMillis(),
                StudyReminderTime.nextOccurrence(now.getTimeInMillis(), 8, 30, tuesdayMask));
    }

    @Test
    public void exactCurrentTimeMovesToTheNextSelectedWeekday() {
        Calendar now = calendar(2025, Calendar.JANUARY, 6, 8, 30);
        int mondayMask = 1 << (Calendar.MONDAY - Calendar.SUNDAY);
        Calendar expected = calendar(2025, Calendar.JANUARY, 13, 8, 30);

        assertEquals(expected.getTimeInMillis(),
                StudyReminderTime.nextOccurrence(now.getTimeInMillis(), 8, 30, mondayMask));
    }

    @Test
    public void rejectsInvalidTimesAndEmptyDaySelection() {
        assertThrows(IllegalArgumentException.class,
                () -> StudyReminderTime.nextOccurrence(0, 24, 0, 1));
        assertThrows(IllegalArgumentException.class,
                () -> StudyReminderTime.nextOccurrence(0, 8, 0, 0));
    }

    private static Calendar calendar(int year, int month, int day, int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month, day, hour, minute, 0);
        return calendar;
    }
}
