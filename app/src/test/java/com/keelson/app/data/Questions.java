package com.keelson.app.data;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/**
 * Questions for tests, made through the real parser.
 */
public final class Questions {

    private Questions() {
    }

    /**
     * Makes a practice question with four options.
     *
     * @param id      Question id
     * @param subject Subject code
     * @param topic   Topic name
     * @param right   Index of the right option
     * @return The question
     */
    public static Question practice(final String id, final String subject, final String topic, final int right) {
        return row(id + "\tpractice\t\t0\t" + subject + "\t" + topic + "\tdirect\t2\tText\tw\u001fx\u001fy\u001fz\t" + right + "\t\tWhy\t");
    }

    /**
     * Makes a question of a test.
     *
     * @param paper  Id of the test
     * @param number Question number
     * @param topic  Topic name
     * @param right  Indexes of the right options, joined with commas as in bank.tsv's list form
     * @return The question
     */
    public static Question past(final String paper, final int number, final String topic, final String right) {
        return row("past-" + paper + "_" + number + "\tpast\t" + paper + "\t" + number + "\tdbms\t" + topic
                + "\tdirect\t3\tText\tw\u001fx\u001fy\u001fz\t" + right + "\tSource\tWhy\tNote");
    }

    /**
     * Makes a question of a mock paper.
     *
     * @param id    Question id
     * @param set   "mock", or "retired" for one replaced in its paper
     * @param paper Id of the mock paper
     * @param place Place in the paper, from 1
     * @return The question
     */
    public static Question mock(final String id, final String set, final String paper, final int place) {
        return row(id + "\t" + set + "\t" + paper + "\t" + place + "\tdbms\tSQL\tdirect\t2\tText\tw\u001fx\u001fy\u001fz\t0\tSource\tWhy\t");
    }

    public static Question card(final String id, final String topic) {
        return row(id + "\tcards\t\t0\tdbms\t" + topic + "\tshort_answer\t1\tFront\t\t\tBack\tWhy\t");
    }

    private static Question row(final String line) {
        try {
            return BankParser.parseQuestions(new StringReader(line)).get(0);
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public static Bank bank(final List<Question> questions) {
        return new Bank(questions, Collections.<Paper>emptyList());
    }

    /**
     * Reads the question bank that is shipped in the app.
     *
     * @return The bank
     * @throws IOException When an asset cannot be read
     */
    public static Bank shipped() throws IOException {
        try (Reader questionFile = asset("bank.tsv"); Reader paperFile = asset("papers.tsv")) {
            List<Question> questions = BankParser.parseQuestions(questionFile);
            return new Bank(questions, BankParser.parsePapers(paperFile, questions));
        }
    }

    public static Reader asset(final String name) throws IOException {
        return new InputStreamReader(new FileInputStream("src/main/assets/" + name), StandardCharsets.UTF_8);
    }
}
