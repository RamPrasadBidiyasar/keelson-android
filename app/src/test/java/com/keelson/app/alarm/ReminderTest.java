package com.keelson.app.alarm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.keelson.app.store.Progress;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.Test;

public class ReminderTest {
    static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    static long at(int h, int m) {
        return LocalDateTime.of(2026, 12, 15, h, m).atZone(IST).toInstant().toEpochMilli();
    }

    @Test
    public void nextTriggerIsTodayWhenAheadElseTomorrow() {
        int[] one = {19 * 60};
        assertEquals(at(19, 0), Reminder.nextTrigger(one, at(8, 30), IST));
        assertEquals(at(19, 0) + 86_400_000L, Reminder.nextTrigger(one, at(19, 0), IST));
    }

    @Test
    public void nextTriggerIsTheNextOfSeveralTimesInTheDay() {
        int[] four = {9 * 60, 13 * 60, 16 * 60, 19 * 60};
        assertEquals(at(9, 0), Reminder.nextTrigger(four, at(7, 0), IST));
        assertEquals(at(13, 0), Reminder.nextTrigger(four, at(9, 0), IST));
        assertEquals(at(16, 0), Reminder.nextTrigger(four, at(15, 59), IST));
        assertEquals(at(9, 0) + 86_400_000L, Reminder.nextTrigger(four, at(19, 0), IST));
    }

    @Test
    public void theLastReminderOfTheDaySaysSo() {
        int[] four = {9 * 60, 13 * 60, 16 * 60, 19 * 60};
        assertEquals("Ten minutes of practice keeps your streak alive.", Reminder.subtext(four, at(13, 0), IST));
        assertEquals("Last reminder today. Ten minutes now will save your streak.", Reminder.subtext(four, at(19, 0), IST));
        assertEquals("Last reminder today. Ten minutes now will save your streak.", Reminder.subtext(four, at(19, 2), IST));
    }

    @Test
    public void messageCountsWhatIsLeftAndStaysQuietOnceMet() {
        Progress p = new Progress();
        p.zone = IST;
        p.goal = 60;
        p.today(at(19, 0)).done = 25;
        assertEquals("Today: 35 questions left", Reminder.message(p, at(19, 0)));
        p.today(at(19, 0)).done = 60;
        assertNull(Reminder.message(p, at(19, 0)));
    }

    @Test
    public void warnsOnlyWhenOnButBlockedByThePhone() {
        assertEquals("Notifications for this app are turned off in the phone's settings. Tap here to turn them on.", Reminder.blockedNote(true, false));
        assertNull(Reminder.blockedNote(true, true));
        assertNull(Reminder.blockedNote(false, false));
    }

    @Test
    public void timeLabelsReadAsTheTimeOfDay() {
        assertEquals("9:00 am", Reminder.label(9 * 60));
        assertEquals("1:30 pm", Reminder.label(13 * 60 + 30));
        assertEquals("7:00 pm", Reminder.label(19 * 60));
        assertEquals("9:15 pm", Reminder.label(21 * 60 + 15));
        assertEquals("12:00 am", Reminder.label(0));
    }
}
