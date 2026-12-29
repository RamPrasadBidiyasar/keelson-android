package com.keelson.app.sched;

/**
 * The revision ladder from the Revision board: a mistake comes back after 1 day, then 3, 7 and 21 days, then it is
 * "known" (mastered). "Forgot" sends a card back to the bottom (tomorrow), "Hard" brings it back in 3 days,
 * "Knew it" moves it one rung up. Days are epoch days in the learner's time zone.
 */
public final class Ladder {
    private Ladder() {}

    /** Gap in days for each rung; step 4 means mastered. */
    public static final int[] DAYS = {1, 3, 7, 21};
    public static final int MASTERED = DAYS.length;
    public static final int HARD_DAYS = 3;
    /** A new card the learner already knew starts at the 7-day rung. */
    private static final int KNOWN_NEW_STEP = 2;

    public static final class Card {
        public int step;
        public long dueDay;
        public int lapses;

        public boolean mastered() {
            return step >= MASTERED;
        }

        public boolean isDue(long today) {
            return !mastered() && dueDay <= today;
        }

        public String encode() {
            return step + "|" + dueDay + "|" + lapses;
        }

        /** Returns null when the text is not a valid encoding. */
        public static Card decode(String s) {
            if (s == null) return null;
            String[] p = s.split("\\|");
            if (p.length != 3) return null;
            try {
                Card c = new Card();
                c.step = Integer.parseInt(p[0]);
                c.dueDay = Long.parseLong(p[1]);
                c.lapses = Integer.parseInt(p[2]);
                return c;
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }

    /** @param prev the card, or null for one never seen before */
    public static Card next(Card prev, Rating r, long today) {
        Card c = new Card();
        if (prev != null) {
            c.step = prev.step;
            c.lapses = prev.lapses;
        }
        switch (r) {
            case AGAIN:
                if (prev != null) c.lapses++;
                c.step = 0;
                break;
            case HARD:
                c.step = Math.max(1, Math.min(c.step, MASTERED - 1));
                c.dueDay = today + HARD_DAYS;
                return c;
            default:
                c.step = prev == null ? KNOWN_NEW_STEP : Math.min(MASTERED, c.step + 1);
                break;
        }
        c.dueDay = c.mastered() ? Long.MAX_VALUE : today + DAYS[c.step];
        return c;
    }

    /** Days until the card returns if it gets this rating, for the button hints; 0 means mastered. */
    public static int gapDays(Card prev, Rating r) {
        Card c = next(prev, r, 0);
        return c.mastered() ? 0 : (int) c.dueDay;
    }
}
