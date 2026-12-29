package com.keelson.app.store;

import com.keelson.app.data.Question;
import com.keelson.app.data.Subjects;
import com.keelson.app.exam.MockSession;
import com.keelson.app.exam.Plan;
import com.keelson.app.exam.Scoring;
import com.keelson.app.sched.Rating;
import com.keelson.app.sched.Ladder;
import com.keelson.app.sched.Streak;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Everything the app remembers about the learner. Pure Java; saved by {@link ProgressCodec}. */
public final class Progress {
    public static final int XP_RIGHT = 10, XP_WRONG = 2;
    /** Time on one question is capped, so a phone left open does not inflate the minutes. */
    public static final long MAX_SPENT_MS = 120_000L;

    public static final class Attempt {
        public int tries, right, last = -1;
        public long at;
        /** Whether the most recent answer was right. */
        public boolean lastRight;
    }

    public static final class Day {
        public int done, right, xp, secs;
        /** Flashcards seen for the first time on this day. */
        public int newCards;
        /** The daily goal while this day was being practised; 0 before anything was done. */
        public int goal;

        public int minutes() {
            return secs / 60;
        }

        /** Practice answers only (revision ratings add to done but not to XP or right). */
        public int answered() {
            return right + (xp - right * XP_RIGHT) / XP_WRONG;
        }
    }

    public ZoneId zone = ZoneId.systemDefault();
    public final Map<String, Attempt> attempts = new HashMap<>();
    public final Map<String, Ladder.Card> revision = new HashMap<>();
    public final TreeMap<Long, Day> days = new TreeMap<>();
    public final TreeMap<String, MockSession> mocks = new TreeMap<>();
    /** Notes chapter key ("dbms/06") → percent of it read. */
    public final Map<String, Integer> noteRead = new HashMap<>();
    /** The exam date, from {@link Plan#EXPECTED_EXAM} until the learner sets the announced one. */
    public LocalDate examDate = Plan.EXPECTED_EXAM;
    /** Exam the learner prepares for: one of the constants of {@link Subjects}. */
    public String exam = Subjects.BOTH;
    /** Whether {@link #examDate} was set by the learner; until then the screens call it expected. */
    public boolean examDateSet;
    public int goal = Plan.GOAL_DEFAULT;
    /** Whether the learner has manually changed {@link #goal} in Settings; false means auto-calculated daily. */
    public boolean goalCustom;
    public boolean remind = true;
    /** Reminder times, minutes after midnight, sorted, 1 to {@link #MAX_REMINDERS}; each is skipped once the goal is met. */
    public int[] remindAt = DEFAULT_REMINDERS.clone();
    public static final int MAX_REMINDERS = 4;
    /** 10:30, 13:00, 16:00, 19:30. */
    public static final int[] DEFAULT_REMINDERS = {10 * 60 + 30, 13 * 60, 16 * 60, 19 * 60 + 30};

    /** Times kept within a day, sorted, without repeats, at most {@link #MAX_REMINDERS}; the defaults if none. */
    public static int[] cleanTimes(int[] times) {
        java.util.TreeSet<Integer> set = new java.util.TreeSet<>();
        for (int t : times) set.add(Math.max(0, Math.min(24 * 60 - 1, t)));
        if (set.isEmpty()) return DEFAULT_REMINDERS.clone();
        int[] out = new int[Math.min(MAX_REMINDERS, set.size())];
        int i = 0;
        for (int t : set) {
            if (i == out.length) break;
            out[i++] = t;
        }
        return out;
    }
    public String lastSubject = "", lastTopic = "";
    /** The notes chapter last opened ("dbms/06"), for "Continue reading". */
    public String lastNote = "";
    /** Scroll position in {@link #lastNote}, 0–1. */
    public float lastNoteAt;
    /** Whether the last thing opened was a notes chapter (else a practice set), for "continue". */
    public boolean lastWasNote;
    /** Light or dark look: "system" (follow the phone, the default), "light" or "dark". */
    public String theme = "system";
    public static final String DEFAULT_COLOURS = "teal";
    /** Colour theme id from ui.Themes: "indigo", "teal" (the default), "plum", "slate" or "clay". */
    public String colours = DEFAULT_COLOURS;
    /** Whether the first-open "Choose your colour" screen has been shown (answered or skipped); it shows only once. */
    public boolean themeAsked;
    /**
     * Names of the screens whose first-visit guide was finished or skipped (see {@code ui.Guide}).
     *
     * <p>A guide whose name is here never shows again, until Settings clears the set.
     */
    public final java.util.Set<String> guidesSeen = new java.util.LinkedHashSet<>();
    /** Notes reader text size step: 0 small, 1 normal, 2 large. */
    public int noteSize = 1;
    /** How the learner takes mocks: "omr" (bubble sheet) or "app" (one question at a time). */
    public String mockMode = "omr";
    public long epochDay(long now) {
        return Instant.ofEpochMilli(now).atZone(zone).toLocalDate().toEpochDay();
    }

    public Day dayAt(long epochDay) {
        Day d = days.get(epochDay);
        if (d == null) days.put(epochDay, d = new Day());
        return d;
    }

    public Day today(long now) {
        return dayAt(epochDay(now));
    }

    /** Records a practice answer: attempt, today's totals and XP; a wrong answer goes into revision. */
    public void record(Question q, int chosen, long now, long spentMs) {
        boolean right = q.accepts(chosen);
        Attempt a = attempts.get(q.id);
        if (a == null) attempts.put(q.id, a = new Attempt());
        a.tries++;
        if (right) a.right++;
        a.last = chosen;
        a.lastRight = right;
        a.at = now;
        Day d = today(now);
        countDone(d);
        if (right) d.right++;
        d.xp += right ? XP_RIGHT : XP_WRONG;
        d.secs += (int) (Math.max(0, Math.min(MAX_SPENT_MS, spentMs)) / 1000);
        if (!right) {
            addToRevision(q.id, now);
        } else if (revision.containsKey(q.id)) {
            revision.put(q.id, Ladder.next(revision.get(q.id), Rating.GOOD, epochDay(now)));
        }
    }

    /**
     * Counts a submitted mock's answers as practice: attempts, today's goal and XP, and wrong ones go into
     * revision. Blank and "not attempted" answers are not attempts.
     */
    public void recordMock(List<Question> qs, MockSession s, long now) {
        for (int k = 0; k < qs.size() && k < s.answers.length; k++) {
            int a = s.answers[k];
            if (a == Scoring.BLANK || a == Scoring.NOT_ATTEMPTED) continue;
            record(qs.get(k), a, now, s.secs[k] * 1000L);
        }
    }

    /** Puts a question on the bottom rung of the revision ladder: it comes back tomorrow. */
    public void addToRevision(String id, long now) {
        revision.put(id, Ladder.next(revision.get(id), Rating.AGAIN, epochDay(now)));
    }

    /** A revision flashcard was rated; it counts toward today's goal. */
    public void rate(String id, Rating r, long now) {
        if (!revision.containsKey(id)) today(now).newCards++;
        revision.put(id, Ladder.next(revision.get(id), r, epochDay(now)));
        countDone(today(now));
    }

    /** One more done; the day keeps the goal it was met with, so a higher goal later cannot undo it. */
    private void countDone(Day d) {
        if (d.goal == 0 || d.done < d.goal) d.goal = Plan.clampGoal(goal);
        d.done++;
    }

    /**
     * Whether the goal was met on that day. The automatic goal rises as the exam nears and when questions are added,
     * so a past day is judged by its own goal (or today's, if that is lower).
     */
    public boolean goalMet(long epochDay) {
        Day d = days.get(epochDay);
        if (d == null) return false;
        int g = Plan.clampGoal(goal);
        if (d.goal > 0) g = Math.min(g, d.goal);
        return d.done >= g;
    }

    /** Ids of revision cards due on the day of {@code now}, most overdue first. */
    public List<String> dueRevision(long now) {
        long today = epochDay(now);
        List<Map.Entry<String, Ladder.Card>> due = new ArrayList<>();
        for (Map.Entry<String, Ladder.Card> e : revision.entrySet()) if (e.getValue().isDue(today)) due.add(e);
        Collections.sort(due, new Comparator<Map.Entry<String, Ladder.Card>>() {
            @Override
            public int compare(Map.Entry<String, Ladder.Card> a, Map.Entry<String, Ladder.Card> b) {
                int c = Long.compare(a.getValue().dueDay, b.getValue().dueDay);
                return c != 0 ? c : a.getKey().compareTo(b.getKey());
            }
        });
        List<String> out = new ArrayList<>(due.size());
        for (Map.Entry<String, Ladder.Card> e : due) out.add(e.getKey());
        return out;
    }

    /** Days in a row on which the daily goal was met, as {@link Streak#count} counts them. */
    public int streak(long todayEpochDay) {
        Set<Long> met = new HashSet<>();
        for (long day : days.keySet()) if (goalMet(day)) met.add(day);
        return Streak.count(met, todayEpochDay);
    }

    /** The streak today would have once today's goal is met. */
    public int streakIfTodayMet(long todayEpochDay) {
        return (goalMet(todayEpochDay - 1) ? streak(todayEpochDay - 1) : 0) + 1;
    }

    public int totalXp() {
        int n = 0;
        for (Day d : days.values()) n += d.xp;
        return n;
    }

    /**
     * Returns the tests handed in so far.
     *
     * @return Submitted sessions, oldest first
     */
    public List<MockSession> submittedMocks() {
        List<MockSession> submitted = new ArrayList<>();
        for (MockSession session : mocks.values()) {
            if (session.submitted) {
                submitted.add(session);
            }
        }
        Collections.sort(submitted, new Comparator<MockSession>() {
            @Override
            public int compare(final MockSession first, final MockSession second) {
                return Long.compare(first.submittedAt, second.submittedAt);
            }
        });
        return submitted;
    }

    /** Tests submitted so far. */
    public int mocksDone() {
        return submittedMocks().size();
    }

    public Plan plan() {
        return new Plan(examDate);
    }
}
