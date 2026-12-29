package com.keelson.app.exam;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import com.keelson.app.store.Progress;
import java.time.LocalDate;
import org.junit.Test;

public class ProgressStatsTest {
    /** Tuesday 15 Dec 2026. */
    static final long TODAY = LocalDate.of(2026, 12, 15).toEpochDay();

    static Progress withDone(int... doneFromOldest) {
        Progress p = new Progress();
        p.goal = 60;
        for (int k = 0; k < doneFromOldest.length; k++) p.dayAt(TODAY - doneFromOldest.length + 1 + k).done = doneFromOldest[k];
        return p;
    }

    @Test
    public void longestStreakIsTheLongestRunOfMetDays() {
        Progress p = withDone(60, 70, 60, 10, 60, 60, 0, 60);
        assertEquals(3, ProgressStats.longestStreak(p));
        assertEquals(0, ProgressStats.longestStreak(new Progress()));
    }

    @Test
    public void readinessCountsAccuracyOnlyForThePartDone() {
        assertEquals(0, ProgressStats.readiness(0, .9, Double.NaN));
        assertEquals(28, ProgressStats.readiness(.5, .8, Double.NaN));
        assertEquals(43, ProgressStats.readiness(.5, .8, 50));
        assertEquals(0, ProgressStats.readiness(0, Double.NaN, -10));
        assertEquals(100, ProgressStats.readiness(1, 1, 100));
    }

    @Test
    public void nextMilestoneSteps() {
        assertEquals(100, ProgressStats.nextMilestone(0, 3403));
        assertEquals(250, ProgressStats.nextMilestone(100, 3403));
        assertEquals(2000, ProgressStats.nextMilestone(1412, 3403));
        assertEquals(3403, ProgressStats.nextMilestone(3100, 3403));
        assertEquals(5000, ProgressStats.nextMilestone(4000, 6694));
        assertEquals(3403, ProgressStats.nextMilestone(3403, 3403));
    }

    @Test
    public void xpByDayAndByWeek() {
        Progress p = new Progress();
        for (int k = 0; k < 28; k++) p.dayAt(TODAY - k).xp = k < 7 ? 10 : k < 14 ? 20 : 0;
        p.dayAt(TODAY).xp = 50;
        assertArrayEquals(new int[]{10, 10, 10, 10, 10, 10, 50}, ProgressStats.xpByDay(p, TODAY, 7));
        assertArrayEquals(new int[]{0, 0, 140, 110}, ProgressStats.xpByWeek(p, TODAY, 4));
    }

    @Test
    public void calendarIsFiveMondayWeeksEndingThisSunday() {
        Progress p = withDone(30, 60);
        int[] cells = ProgressStats.calendar(p, TODAY);
        assertEquals(35, cells.length);
        long firstDay = ProgressStats.calendarStart(TODAY);
        assertEquals(LocalDate.of(2026, 11, 16).toEpochDay(), firstDay);
        int today = (int) (TODAY - firstDay);
        assertEquals(ProgressStats.MET, cells[today]);
        assertEquals(ProgressStats.SOME, cells[today - 1]);
        assertEquals(ProgressStats.NONE, cells[today - 2]);
        assertEquals(ProgressStats.FUTURE, cells[today + 1]);
        assertEquals(ProgressStats.FUTURE, cells[34]);
    }
}
