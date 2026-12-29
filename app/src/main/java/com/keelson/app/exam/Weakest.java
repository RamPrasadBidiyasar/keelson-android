package com.keelson.app.exam;

import com.keelson.app.data.Bank;
import com.keelson.app.data.Question;
import com.keelson.app.data.Subjects;
import com.keelson.app.store.Progress;
import java.util.List;

/** Home's "Weak topic" and "Syllabus covered". */
public final class Weakest {
    private Weakest() {}

    /**
     * The topic with the lowest accuracy among those with at least {@code minAttempts} answers:
     * {subjectCode, topic, accuracy text, practicable question count}, or null when no topic has enough answers.
     */
    public static String[] topic(Bank bank, Progress p, int minAttempts) {
        String[] best = null;
        double bestAcc = 2;
        for (String code : Subjects.codes(p.exam)) {
            for (String topic : bank.topics(code)) {
                List<Question> qs = bank.byTopic(code, topic);
                int[] at = Stats.attempts(qs, p);
                if (at[1] < minAttempts) continue;
                double acc = at[0] / (double) at[1];
                if (acc < bestAcc) {
                    bestAcc = acc;
                    best = new String[]{code, topic, Stats.accuracy(at[0], at[1]),
                            String.valueOf(PracticeSet.available(qs, p).size())};
                }
            }
        }
        return best;
    }

    /** Percent of the questions of the learner's exam answered at least once. */
    public static int coverage(Bank bank, Progress p) {
        int seen = 0, total = 0;
        for (String code : Subjects.codes(p.exam)) {
            for (Question question : bank.bySubject(code)) {
                total++;
                seen += p.attempts.containsKey(question.id) ? 1 : 0;
            }
        }
        return total == 0 ? 0 : (int) Math.floor(seen * 100.0 / total);
    }
}
