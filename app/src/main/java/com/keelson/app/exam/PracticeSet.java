package com.keelson.app.exam;

import com.keelson.app.data.Question;
import com.keelson.app.sched.Ladder;
import com.keelson.app.store.Progress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/** Picks the questions for one practice set. */
public final class PracticeSet {
    private PracticeSet() {}

    /** Sets of 10; timed sets of 20 at the exam's 72 seconds a question. */
    public static final int SIZE = 10, TIMED_SIZE = 20, TIMED_SECONDS_PER_QUESTION = 72;
    /** A topic counts as weak below this accuracy once it has this many attempts. */
    static final double WEAK_ACCURACY = .6;
    static final int WEAK_MIN_TRIES = 3;

    /** Questions of this level are the hard ones. */
    private static final int HARD = 3;

    /**
     * How the questions of a set are chosen.
     */
    public enum Mode {
        /** Unseen first, then the weakest. */
        NEW_FIRST,
        /** Questions answered wrong before and due today. */
        WRONG_ONLY,
        /** Real RPSC questions, whether or not their test has been taken. */
        PAST_ONLY,
        /** Questions of the highest level. */
        HARD_ONLY,
        /** Mixed, at least half from weak topics. */
        QUICK,
        /** Random. */
        MIXED
    }

    /**
     * Returns the questions that can come up in ordinary practice: all but those of tests not yet submitted, so that a
     * test stays unseen until it is taken. A past question opens when its subject test or its full paper is taken.
     *
     * @param pool     Questions to choose from
     * @param progress Learner's progress
     * @return The questions left, in the same order
     */
    public static List<Question> available(final List<Question> pool, final Progress progress) {
        List<Question> open = new ArrayList<>(pool.size());
        for (Question question : pool) {
            String fullPaper = question.paper.contains(".") ? question.paper.substring(0, question.paper.indexOf('.')) : question.paper;
            if (question.paper.isEmpty() || isSubmitted(progress.mocks.get(question.paper)) || isSubmitted(progress.mocks.get(fullPaper))) {
                open.add(question);
            }
        }
        return open;
    }

    private static boolean isSubmitted(final MockSession test) {
        return test != null && test.submitted;
    }

    public static List<Question> build(List<Question> pool, final Progress p, int size, Mode mode, long seed, long now) {
        List<Question> qs = mode == Mode.PAST_ONLY ? new ArrayList<>(pool) : available(pool, p);
        Random rnd = new Random(seed);
        Collections.shuffle(qs, rnd);
        switch (mode) {
            case WRONG_ONLY: {
                final long today = p.epochDay(now);
                List<Question> due = new ArrayList<>();
                for (Question q : qs) {
                    Ladder.Card c = p.revision.get(q.id);
                    if (c != null && c.isDue(today)) due.add(q);
                }
                Collections.sort(due, new Comparator<Question>() {
                    @Override
                    public int compare(Question a, Question b) {
                        return Long.compare(p.revision.get(a.id).dueDay, p.revision.get(b.id).dueDay);
                    }
                });
                qs = due;
                break;
            }
            case PAST_ONLY: {
                List<Question> past = new ArrayList<>();
                for (Question question : qs) {
                    if (question.isPast()) {
                        past.add(question);
                    }
                }
                qs = newFirst(past, p);
                break;
            }
            case HARD_ONLY: {
                List<Question> hard = new ArrayList<>();
                for (Question question : qs) {
                    if (question.level == HARD) {
                        hard.add(question);
                    }
                }
                qs = newFirst(hard, p);
                break;
            }
            case QUICK:
                qs = quick(qs, p, size);
                break;
            case NEW_FIRST:
                qs = newFirst(qs, p);
                break;
            default:
                break;
        }
        return new ArrayList<>(qs.subList(0, Math.min(size, qs.size())));
    }

    /** Weak-topic questions first (at least half the set when there are enough), the rest from everything else. */
    private static List<Question> quick(List<Question> shuffled, Progress p, int size) {
        java.util.Map<String, int[]> acc = new java.util.HashMap<>();
        for (Question q : shuffled) {
            Progress.Attempt a = p.attempts.get(q.id);
            if (a == null) continue;
            int[] t = acc.get(q.subjectCode + "|" + q.topic);
            if (t == null) acc.put(q.subjectCode + "|" + q.topic, t = new int[2]);
            t[0] += a.right;
            t[1] += a.tries;
        }
        List<Question> weak = new ArrayList<>(), rest = new ArrayList<>();
        for (Question q : shuffled) {
            int[] t = acc.get(q.subjectCode + "|" + q.topic);
            boolean isWeak = t != null && t[1] >= WEAK_MIN_TRIES && t[0] < WEAK_ACCURACY * t[1];
            (isWeak ? weak : rest).add(q);
        }
        weak = newFirst(weak, p);
        int fromWeak = Math.min(weak.size(), Math.max((size + 1) / 2, size - rest.size()));
        List<Question> out = new ArrayList<>(weak.subList(0, fromWeak));
        out.addAll(rest);
        out.addAll(weak.subList(fromWeak, weak.size()));
        return out;
    }

    /** Unattempted first (in the given order), then attempted ones from the lowest accuracy up. Stable. */
    private static List<Question> newFirst(List<Question> qs, final Progress p) {
        List<Question> out = new ArrayList<>(qs);
        Collections.sort(out, new Comparator<Question>() {
            @Override
            public int compare(Question a, Question b) {
                return Double.compare(rank(p.attempts.get(a.id)), rank(p.attempts.get(b.id)));
            }
        });
        return out;
    }

    private static double rank(Progress.Attempt a) {
        if (a == null || a.tries == 0) return -1;
        return a.right / (double) a.tries;
    }

    /**
     * Returns how much of a pool has been answered right at least once.
     *
     * @param pool     Questions of a topic or subject
     * @param progress Learner's progress
     * @return Share of the practisable questions, 0 to 1
     */
    public static float mastery(final List<Question> pool, final Progress progress) {
        List<Question> open = available(pool, progress);
        int known = 0;
        for (Question question : open) {
            Progress.Attempt attempt = progress.attempts.get(question.id);
            if (attempt != null && attempt.right > 0) {
                known++;
            }
        }
        return open.isEmpty() ? 0 : known / (float) open.size();
    }

    /** Mastery level 0..5 shown as dots on the Topic board and as "Level N": one level per full 20%. */
    public static int level(float mastery) {
        return Math.max(0, Math.min(5, (int) Math.floor(mastery * 5 + 1e-6)));
    }
}
