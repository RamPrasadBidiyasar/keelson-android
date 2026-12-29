package com.keelson.app.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads bank.tsv and papers.tsv as written by tools/pack_bank.py, which lists the fields of a line in order.
 */
public final class BankParser {

    private static final String LIST_SEPARATOR = "\u001f";
    private static final char PACKED_TAB = '\u001d';
    private static final int QUESTION_FIELDS = 14, PAPER_FIELDS = 6;
    private static final int OPTIONS_FIELD = 9, RIGHT_FIELD = 10, MEMBERS_FIELD = 5;

    private BankParser() {
    }

    /**
     * Reads the questions and flashcards.
     *
     * @param source Content of bank.tsv
     * @return Rows in file order; lines with a wrong number of fields are left out
     * @throws IOException When the source cannot be read
     */
    public static List<Question> parseQuestions(final Reader source) throws IOException {
        List<Question> questions = new ArrayList<>();
        for (String[] fields : rows(source, QUESTION_FIELDS)) {
            List<String> options = split(fields[OPTIONS_FIELD]);
            List<Integer> rightOptions = new ArrayList<>();
            for (String index : split(fields[RIGHT_FIELD])) {
                rightOptions.add(Integer.parseInt(index));
            }
            questions.add(new Question(fields, options, Collections.unmodifiableList(rightOptions)));
        }
        return questions;
    }

    /**
     * Reads the tests and collects their questions.
     *
     * @param source    Content of papers.tsv
     * @param questions All questions, those of a test in paper order
     * @return Tests in file order; a test none of whose questions is known is left out
     * @throws IOException When the source cannot be read
     */
    public static List<Paper> parsePapers(final Reader source, final List<Question> questions) throws IOException {
        Map<String, List<Question>> questionsByPaper = new LinkedHashMap<>();
        Map<String, Question> questionsById = new HashMap<>();
        for (Question question : questions) {
            questionsById.put(question.id, question);
            if (!question.paper.isEmpty() && !question.isRetired()) {
                if (!questionsByPaper.containsKey(question.paper)) {
                    questionsByPaper.put(question.paper, new ArrayList<Question>());
                }
                questionsByPaper.get(question.paper).add(question);
            }
        }
        List<Paper> papers = new ArrayList<>();
        for (String[] fields : rows(source, PAPER_FIELDS)) {
            List<Question> members = fields[MEMBERS_FIELD].isEmpty() ? questionsByPaper.get(fields[0])
                    : listed(split(fields[MEMBERS_FIELD]), questionsById);
            if (members != null && !members.isEmpty()) {
                papers.add(new Paper(fields[0], fields[1], fields[2], Integer.parseInt(fields[3]), Integer.parseInt(fields[4]), members));
            }
        }
        return papers;
    }

    /** The known questions among the listed ids, in list order. */
    private static List<Question> listed(final List<String> ids, final Map<String, Question> questionsById) {
        List<Question> members = new ArrayList<>(ids.size());
        for (String id : ids) {
            if (questionsById.containsKey(id)) {
                members.add(questionsById.get(id));
            }
        }
        return members;
    }

    private static List<String[]> rows(final Reader source, final int fieldCount) throws IOException {
        BufferedReader reader = new BufferedReader(source, 1 << 16);
        List<String[]> rows = new ArrayList<>();
        String line;
        while ((line = reader.readLine()) != null) {
            String[] fields = line.split("\t", -1);
            if (fields.length == fieldCount) {
                for (int index = 0; index < fieldCount; index++) {
                    fields[index] = fields[index].replace("\\n", "\n").replace(PACKED_TAB, '\t');
                }
                rows.add(fields);
            }
        }
        return rows;
    }

    private static List<String> split(final String list) {
        if (list.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> parts = new ArrayList<>();
        Collections.addAll(parts, list.split(LIST_SEPARATOR, -1));
        return Collections.unmodifiableList(parts);
    }
}
