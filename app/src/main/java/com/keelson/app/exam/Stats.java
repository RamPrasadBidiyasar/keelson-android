package com.keelson.app.exam;

/** Number formatting shared by the screens. */
public final class Stats {
    private Stats() {}

    /** "78%", or "—" when nothing has been attempted. */
    public static String accuracy(int right, int total) {
        if (total <= 0) return "—";
        return Math.round(right * 100.0 / total) + "%";
    }

    /** Accuracy as 0..1, or -1 when nothing has been attempted. */
    public static float ratio(int right, int total) {
        return total <= 0 ? -1f : right / (float) total;
    }

    /** {right, tries} over all attempts at these questions. */
    public static int[] attempts(java.util.List<com.keelson.app.data.Question> qs, com.keelson.app.store.Progress p) {
        int right = 0, tries = 0;
        for (com.keelson.app.data.Question q : qs) {
            com.keelson.app.store.Progress.Attempt a = p.attempts.get(q.id);
            if (a == null) continue;
            right += a.right;
            tries += a.tries;
        }
        return new int[]{right, tries};
    }

    /**
     * Counts the questions that have been answered at least once.
     *
     * @param questions Questions to look at
     * @param progress  Learner's progress
     * @return How many of them have an attempt
     */
    public static int solved(final java.util.List<com.keelson.app.data.Question> questions, final com.keelson.app.store.Progress progress) {
        int solved = 0;
        for (com.keelson.app.data.Question question : questions) {
            if (progress.attempts.containsKey(question.id)) {
                solved++;
            }
        }
        return solved;
    }

    /** "45%", or "—" when nothing has been attempted yet. */
    public static String percentOrDash(int pct, int attempts) {
        return attempts == 0 ? "—" : pct + "%";
    }
}
