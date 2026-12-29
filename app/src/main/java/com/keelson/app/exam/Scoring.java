package com.keelson.app.exam;

import com.keelson.app.data.Question;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

/**
 * RPSC marking, as printed on the 2024 papers: 1 mark for a right answer, one third off for a wrong answer or when none
 * of the five circles is filled, and nothing for the fifth circle, "Question not attempted".
 */
public final class Scoring {

    /** Answer value of a question with no circle filled. */
    public static final int BLANK = -1;
    /** Answer value of the fifth circle, "Question not attempted". */
    public static final int NOT_ATTEMPTED = 4;
    /** Circles for each question on the OMR sheet: four options and "Question not attempted". */
    public static final int CIRCLES = 5;
    /** More than this share of blank questions disqualifies a candidate. */
    private static final double BLANK_LIMIT = .1;
    private static final int THIRDS_PER_MARK = 3;

    private Scoring() {
    }

    /**
     * What became of one question.
     */
    public enum Outcome {
        RIGHT, WRONG, NOT_ATTEMPTED, BLANK
    }

    /**
     * Judges one answer.
     *
     * @param question Question that was asked
     * @param answer   Index of the chosen option, {@link #NOT_ATTEMPTED} or {@link #BLANK}
     * @return The outcome
     */
    public static Outcome outcome(final Question question, final int answer) {
        if (answer == BLANK) {
            return Outcome.BLANK;
        }
        if (answer == NOT_ATTEMPTED) {
            return Outcome.NOT_ATTEMPTED;
        }
        return question.accepts(answer) ? Outcome.RIGHT : Outcome.WRONG;
    }

    /**
     * Counts of outcomes, for a paper or for one subject of it.
     */
    public static class Tally {
        public int right, wrong, notAttempted, blank;

        void add(final Outcome outcome) {
            switch (outcome) {
                case RIGHT:
                    right++;
                    break;
                case WRONG:
                    wrong++;
                    break;
                case NOT_ATTEMPTED:
                    notAttempted++;
                    break;
                default:
                    blank++;
            }
        }

        public int questions() {
            return right + wrong + notAttempted + blank;
        }

        public double marks() {
            return (right * THIRDS_PER_MARK - wrong - blank) / (double) THIRDS_PER_MARK;
        }

        /**
         * Returns the marks as a share of the full marks.
         *
         * @return Percentage, below 0 when the deductions are larger; 0 without questions
         */
        public double percent() {
            return questions() == 0 ? 0 : 100 * marks() / questions();
        }
    }

    /**
     * The tally of a whole paper, with one tally per subject and per topic in paper order.
     */
    public static final class Result extends Tally {
        public final LinkedHashMap<String, Tally> perSubject = new LinkedHashMap<>();
        public final LinkedHashMap<String, Tally> perTopic = new LinkedHashMap<>();

        public boolean isDisqualified() {
            return blank > BLANK_LIMIT * questions();
        }
    }

    /**
     * Marks a paper.
     *
     * @param questions Questions in paper order
     * @param answers   Answer of each question, as many as there are questions
     * @return The result
     */
    public static Result score(final List<Question> questions, final int[] answers) {
        Result result = new Result();
        for (int index = 0; index < questions.size(); index++) {
            Question question = questions.get(index);
            Outcome outcome = outcome(question, answers[index]);
            result.add(outcome);
            tally(result.perSubject, question.subjectCode).add(outcome);
            tally(result.perTopic, question.topic).add(outcome);
        }
        return result;
    }

    private static Tally tally(final LinkedHashMap<String, Tally> tallies, final String key) {
        if (!tallies.containsKey(key)) {
            tallies.put(key, new Tally());
        }
        return tallies.get(key);
    }

    /**
     * Formats marks.
     *
     * @param marks Marks, a multiple of one third
     * @return Text such as "23" or "18.67"
     */
    public static String marksText(final double marks) {
        return marks == Math.rint(marks) ? String.valueOf((int) marks) : String.format(Locale.US, "%.2f", marks);
    }
}
