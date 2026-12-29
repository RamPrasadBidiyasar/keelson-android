package com.keelson.app.exam;

import java.util.Arrays;

/**
 * One mock attempt in progress or finished. Time counts only while the screen is open (resume..pause), so an
 * interruption does not eat the time of the paper.
 */
public final class MockSession {
    public static final String MODE_APP = "app", MODE_OMR = "omr";

    /** Id of the test, see {@code data.Paper}. */
    public final String paper;
    /** Time allowed, in minutes. */
    public final int minutes;
    public final String mode;
    public final int[] answers;
    public final boolean[] marked;
    /** Seconds the learner spent with each question on screen. */
    public final int[] secs;
    public boolean submitted;
    /** Time already spent in closed stretches. */
    private long elapsedMs;
    /** When the current open stretch began; meaningful only while running. */
    private long resumedAt;
    private boolean running;
    /** Wall-clock time of submission, for history. */
    public long submittedAt;
    /**
     * Ids of the questions, place by place, as they were when the attempt began; see {@code data.Bank#asTaken}.
     *
     * <p>Empty for an attempt saved before app 2.1.
     */
    public String[] questionIds = new String[0];

    public MockSession(final String paper, final int count, final int minutes, final String mode) {
        this.paper = paper;
        this.minutes = minutes;
        this.mode = mode;
        answers = new int[count];
        Arrays.fill(answers, Scoring.BLANK);
        marked = new boolean[count];
        secs = new int[count];
    }

    public void resume(long now) {
        if (!running) {
            resumedAt = now;
            running = true;
        }
    }

    public void pause(long now) {
        if (running) {
            elapsedMs += Math.max(0, now - resumedAt);
            running = false;
        }
    }

    public long elapsed(long now) {
        return elapsedMs + (running ? Math.max(0, now - resumedAt) : 0);
    }

    public long remainingMs(long now) {
        return Math.max(0, minutes * 60_000L - elapsed(now));
    }

    /**
     * Returns the time left when the paper's own time is followed by minutes in which only circle E may be filled.
     *
     * @param now          Wall-clock time
     * @param extraMinutes Minutes after the paper's time, see {@code data.Paper#extraMinutes}
     * @return Milliseconds, 0 once all the time is used
     */
    public long remainingWithExtraMs(final long now, final int extraMinutes) {
        return Math.max(0, (minutes + extraMinutes) * 60_000L - elapsed(now));
    }

    /** Nothing answered and nothing marked: the paper was only opened. */
    public boolean untouched() {
        for (int a : answers) if (a != Scoring.BLANK) return false;
        for (boolean m : marked) if (m) return false;
        return true;
    }

    public int answeredCount() {
        int n = 0;
        for (int a : answers) if (a != Scoring.BLANK) n++;
        return n;
    }

    public boolean isRunning() {
        return running;
    }

    /**
     * Writes the attempt as one line of the progress file.
     *
     * <p>Fields: paper|mode|submitted|elapsed|submittedAt|answers(csv)|marked(0/1 string)|secs(csv)|minutes, and since
     * app 2.1 |questionIds(csv). An attempt without question ids keeps the nine fields, so that its line stays as it was.
     * Pause before encoding.
     *
     * @return The encoded attempt
     */
    public String encode() {
        StringBuilder a = new StringBuilder();
        StringBuilder m = new StringBuilder();
        StringBuilder t = new StringBuilder();
        for (int i = 0; i < answers.length; i++) {
            if (i > 0) {
                a.append(',');
                t.append(',');
            }
            a.append(answers[i]);
            m.append(marked[i] ? '1' : '0');
            t.append(secs[i]);
        }
        String line = paper + "|" + mode + "|" + (submitted ? 1 : 0) + "|" + elapsedMs + "|" + submittedAt + "|" + a + "|" + m + "|" + t + "|" + minutes;
        return questionIds.length == 0 ? line : line + "|" + String.join(",", questionIds);
    }

    /**
     * Reads an attempt written by {@link #encode}, with or without question ids.
     *
     * @param s One line of the progress file
     * @return The attempt, paused; null for text that is not a valid encoding
     */
    public static MockSession decode(String s) {
        if (s == null) return null;
        String[] p = s.split("\\|", -1);
        if (p.length != 9 && p.length != 10) return null;
        try {
            String[] a = p[5].split(",");
            MockSession m = new MockSession(p[0], a.length, Integer.parseInt(p[8]), p[1]);
            m.submitted = "1".equals(p[2]);
            m.elapsedMs = Long.parseLong(p[3]);
            m.submittedAt = Long.parseLong(p[4]);
            for (int i = 0; i < a.length; i++) m.answers[i] = Integer.parseInt(a[i]);
            for (int i = 0; i < a.length && i < p[6].length(); i++) m.marked[i] = p[6].charAt(i) == '1';
            String[] t = p[7].split(",");
            for (int i = 0; i < a.length && i < t.length; i++) m.secs[i] = Integer.parseInt(t[i]);
            if (p.length == 10 && !p[9].isEmpty()) {
                m.questionIds = p[9].split(",");
            }
            return m;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
