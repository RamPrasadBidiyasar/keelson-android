package com.keelson.app.data;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * A timed test: its title, time limit and questions in paper order.
 *
 * <p>There are three kinds. A test of one subject is the part of an official paper on that subject. A full past paper
 * is an official paper taken whole. A mock paper is one of the two papers of a mock: Paper I ({@code mock_p1_NN}) is
 * shared by both exams, Paper II is {@code mock_prog_p2_NN} for Programmer and {@code mock_acp_p2_NN} for ACP. Whole
 * papers, mocks and full past papers alike, get {@link #extraMinutes} for circle E, as in the exam.
 */
public final class Paper {

    private static final String MOCK_PREFIX = "mock_", MOCK_PAPER_ONE = "mock_p1_";

    /** Id such as "prog_2024_p1.DB", "prog_2024_p1" or "mock_p1_03"; saved with the learner's attempt. */
    public final String id;
    public final String title;
    /** Exam it belongs to: {@link Subjects#PROGRAMMER}, {@link Subjects#ACP} or {@link Subjects#BOTH}. */
    public final String exam;
    public final int minutes;
    /** Minutes after {@link #minutes} in which only circle E may be filled on blank questions; 0 for a test of one subject. */
    public final int extraMinutes;
    public final List<Question> questions;

    Paper(final String id, final String title, final String exam, final int minutes, final int extraMinutes,
          final List<Question> questions) {
        this.id = id;
        this.title = title;
        this.exam = exam;
        this.minutes = minutes;
        this.extraMinutes = extraMinutes;
        this.questions = Collections.unmodifiableList(questions);
    }

    /**
     * Tells whether the test belongs to the learner's exam.
     *
     * @param exam The learner's choice in Settings
     * @return True when either side is {@link Subjects#BOTH} or both name the same exam
     */
    public boolean isFor(final String exam) {
        return Subjects.BOTH.equals(exam) || Subjects.BOTH.equals(this.exam) || this.exam.equals(exam);
    }

    /**
     * Tells whether this is a whole exam paper, a mock or a full past paper, rather than the part on one subject.
     *
     * @return True when the paper has extra minutes for circle E
     */
    public boolean isWhole() {
        return extraMinutes > 0;
    }

    public boolean isMock() {
        return id.startsWith(MOCK_PREFIX);
    }

    /**
     * Returns the number of the mock this paper belongs to.
     *
     * @return 1 to 15 for a mock paper, 0 for any other test
     */
    public int mockNumber() {
        return isMock() ? Integer.parseInt(id.substring(id.lastIndexOf('_') + 1)) : 0;
    }

    /**
     * Returns the id of the other paper of the same mock: Paper II of the given exam for a Paper I, Paper I for a
     * Paper II.
     *
     * @param exam {@link Subjects#PROGRAMMER} or {@link Subjects#ACP}; only used for a Paper I
     * @return The id, or null for a test that is no mock
     */
    public String mockPartnerId(final String exam) {
        if (!isMock()) {
            return null;
        }
        String number = String.format(Locale.US, "%02d", mockNumber());
        if (!id.startsWith(MOCK_PAPER_ONE)) {
            return MOCK_PAPER_ONE + number;
        }
        return MOCK_PREFIX + (Subjects.PROGRAMMER.equals(exam) ? "prog" : "acp") + "_p2_" + number;
    }
}
