package com.keelson.app.data;

import java.util.List;

/**
 * One question or flashcard from the bank, immutable.
 */
public final class Question {

    public final String id;
    /**
     * The source file group: "practice", "past" (a real RPSC question), "mock" (only in its mock paper), "retired" (a
     * mock question replaced in its paper, kept for the attempts made with it) or "cards".
     */
    public final String set;
    /** Id of the test this question belongs to (see {@link Paper}); empty when it is in none. */
    public final String paper;
    /** Question number in its official paper, or place in its mock paper; 0 for practice questions. */
    public final int number;
    public final String subjectCode, topic;
    public final Format format;
    /** 1 easy, 2 medium, 3 hard. */
    public final int level;
    /** What is asked; may have several lines, with code and tables between lines of three backticks. */
    public final String text;
    public final List<String> options;
    /** Indexes of the right options; empty for a flashcard, or when no printed option is right. */
    public final List<Integer> rightOptions;
    /** A flashcard's answer, or where a past or mock question comes from ("ACP 2024, Paper I, Q41"). */
    public final String back;
    public final String explanation;
    /** A remark on a doubtful official key or a faulty question; usually empty. */
    public final String note;

    /**
     * Reads a question from one line of bank.tsv, whose fields tools/pack_bank.py lists in order.
     *
     * @param fields The 14 fields, with line breaks already restored
     * @param options Option texts, empty for a flashcard
     * @param rightOptions Indexes of the right options
     */
    Question(final String[] fields, final List<String> options, final List<Integer> rightOptions) {
        id = fields[0];
        set = fields[1];
        paper = fields[2];
        number = Integer.parseInt(fields[3]);
        subjectCode = fields[4];
        topic = fields[5];
        format = Format.of(fields[6]);
        level = Integer.parseInt(fields[7]);
        text = fields[8];
        this.options = options;
        this.rightOptions = rightOptions;
        back = fields[11];
        explanation = fields[12];
        note = fields[13];
    }

    public boolean hasOptions() {
        return !options.isEmpty();
    }

    /**
     * Returns whether this is a real question from an official paper.
     *
     * @return True for past questions, false for practice questions and flashcards
     */
    public boolean isPast() {
        return "past".equals(set);
    }

    /**
     * Returns whether this question belongs to a mock paper, now or before it was replaced. Such questions are kept
     * out of practice and of the question counts; they are seen in their mock, and in revision once answered wrongly
     * there.
     *
     * @return True for mock questions, retired ones included
     */
    public boolean isMock() {
        return "mock".equals(set) || isRetired();
    }

    /**
     * Returns whether this mock question was replaced in its paper by a newer one.
     *
     * <p>It no longer belongs to the paper, but {@link #paper} and {@link #number} still name the place it held, so
     * that an attempt made with it is scored against it.
     *
     * @return True for a retired mock question
     */
    public boolean isRetired() {
        return "retired".equals(set);
    }

    /**
     * Tells whether an option counts as right. When no printed option is right, every choice counts, since the learner
     * cannot do better.
     *
     * @param option Index of the chosen option
     * @return Whether it is accepted
     */
    public boolean accepts(final int option) {
        return rightOptions.isEmpty() || rightOptions.contains(option);
    }

    /**
     * Returns the right options as letters.
     *
     * @return Text such as "B", "A or C", or "none" when no printed option is right
     */
    public String rightLetters() {
        if (rightOptions.isEmpty()) {
            return "none";
        }
        StringBuilder letters = new StringBuilder();
        for (int option : rightOptions) {
            letters.append(letters.length() > 0 ? " or " : "").append(letter(option));
        }
        return letters.toString();
    }

    /**
     * Returns the letter shown on an option.
     *
     * @param option Option index, 0 for the first
     * @return "A" for 0, "B" for 1 and so on
     */
    public static String letter(final int option) {
        return String.valueOf((char) ('A' + option));
    }
}
