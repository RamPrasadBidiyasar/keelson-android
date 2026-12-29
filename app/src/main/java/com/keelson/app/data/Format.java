package com.keelson.app.data;

/**
 * How a question is asked. {@link #of} maps the names written by tools/pack_bank.py.
 */
public enum Format {
    DIRECT("Direct"),
    /** "Which one is not ...". */
    EXCEPTION("Which is not"),
    /** Numbered statements to judge. */
    STATEMENTS("Statements"),
    /** Two columns to match. */
    MATCH("Matching"),
    ASSERTION("Assertion and reason"),
    /** A calculation, a query or code to work out. */
    WORKED("Work it out"),
    /** A revision flashcard: no options, the answer is on the back. */
    SHORT_ANSWER("Flashcard");

    public final String label;

    Format(final String label) {
        this.label = label;
    }

    /**
     * Returns the format for a name from bank.tsv.
     *
     * @param name Lower-case format name, for example {@code "short_answer"}
     * @return The format, or {@link #DIRECT} for an unknown name
     */
    public static Format of(final String name) {
        for (Format format : values()) {
            if (format.name().equalsIgnoreCase(name)) {
                return format;
            }
        }
        return DIRECT;
    }
}
