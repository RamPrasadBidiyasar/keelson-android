package com.keelson.app.sched;

import java.util.Set;

public final class Streak {
    private Streak() {}

    /**
     * Consecutive days with at least one review, counting back from today. If today has no review
     * yet the streak still counts through yesterday, so it does not read zero first thing in the morning.
     *
     * @param activeDays epoch days (LocalDate.toEpochDay) that had a review
     */
    public static int count(Set<Long> activeDays, long today) {
        long day = activeDays.contains(today) ? today : today - 1;
        int n = 0;
        while (activeDays.contains(day)) {
            n++;
            day--;
        }
        return n;
    }
}
