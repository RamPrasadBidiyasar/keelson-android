package com.keelson.app.exam;

import com.keelson.app.store.Progress;
import java.time.DayOfWeek;
import java.time.LocalDate;

/** Numbers behind the Progress board: readiness, streak calendar, XP bars, milestones. */
public final class ProgressStats {
    private ProgressStats() {}

    public static final int NONE = 0, SOME = 1, MET = 2, FUTURE = 3;
    private static final int[] STEPS = {100, 250, 500, 1000, 2000, 3000, 4000, 5000, 6000};

    /** The longest run of consecutive days on which the goal was met. */
    public static int longestStreak(Progress p) {
        int best = 0, run = 0;
        long prev = Long.MIN_VALUE;
        for (long day : p.days.keySet()) {
            if (!p.goalMet(day)) {
                run = 0;
                continue;
            }
            run = day == prev + 1 ? run + 1 : 1;
            prev = day;
            best = Math.max(best, run);
        }
        return best;
    }

    /**
     * Returns the exam readiness: 70% is the part of the syllabus done, weighted with the accuracy in it, and 30% the
     * result of the last tests.
     *
     * @param coverage    Share of the questions answered at least once, 0 to 1
     * @param accuracy    Share of right answers, 0 to 1, or NaN without answers
     * @param testPercent Average result of the last tests in percent, or NaN without tests
     * @return 0 to 100
     */
    public static int readiness(final double coverage, final double accuracy, final double testPercent) {
        double known = Double.isNaN(accuracy) ? 0 : coverage * accuracy;
        double tests = Double.isNaN(testPercent) ? 0 : Math.max(0, testPercent) / 100;
        return (int) Math.round(100 * (.7 * known + .3 * tests));
    }

    /** The next round number of questions to reach, never past {@code total}. */
    public static int nextMilestone(int done, int total) {
        for (int s : STEPS) if (s > done && s < total) return s;
        return total;
    }

    /** XP of the last {@code n} days, oldest first, ending today. */
    public static int[] xpByDay(Progress p, long today, int n) {
        int[] out = new int[n];
        for (int k = 0; k < n; k++) {
            Progress.Day d = p.days.get(today - (n - 1 - k));
            out[k] = d == null ? 0 : d.xp;
        }
        return out;
    }

    /** XP of the last {@code n} rolling 7-day weeks, oldest first, the last one ending today. */
    public static int[] xpByWeek(Progress p, long today, int n) {
        int[] days = xpByDay(p, today, n * 7);
        int[] out = new int[n];
        for (int k = 0; k < days.length; k++) out[k / 7] += days[k];
        return out;
    }

    /** First day (a Monday) of the five-week calendar that ends with this week's Sunday. */
    public static long calendarStart(long today) {
        LocalDate d = LocalDate.ofEpochDay(today);
        return d.with(DayOfWeek.MONDAY).minusWeeks(4).toEpochDay();
    }

    /** 35 cells, Monday first: FUTURE after today, MET when the goal was met, SOME for any practice, else NONE. */
    public static int[] calendar(Progress p, long today) {
        long start = calendarStart(today);
        int[] out = new int[35];
        for (int k = 0; k < 35; k++) {
            long day = start + k;
            Progress.Day d = p.days.get(day);
            out[k] = day > today ? FUTURE : d == null || d.done == 0 ? NONE : p.goalMet(day) ? MET : SOME;
        }
        return out;
    }
}
