package com.keelson.app.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Indexed, read-only view of the questions and tests, with the revision flashcards kept apart. Mock questions are
 * reached only through their papers and {@link #byId}, so practice and the question counts never include them.
 */
public final class Bank {

    private final List<Question> all;
    private final List<Question> cards;
    private final Map<String, Question> byId = new HashMap<>();
    /** Subject code to topic name to questions, topics in syllabus order. */
    private final Map<String, Map<String, List<Question>>> byTopic = new HashMap<>();
    private final Map<String, Paper> papers = new LinkedHashMap<>();
    /** Paper id to the mock questions replaced in it, in the order they were retired. */
    private final Map<String, List<Question>> retiredByPaper = new HashMap<>();

    /**
     * Indexes the content of the bank files.
     *
     * @param rows   Questions with options and flashcards, in file order
     * @param papers Tests in the order they are shown
     */
    public Bank(final List<Question> rows, final List<Paper> papers) {
        List<Question> questions = new ArrayList<>(rows.size());
        List<Question> flashcards = new ArrayList<>();
        for (Question row : rows) {
            byId.put(row.id, row);
            if (row.isRetired()) {
                if (!retiredByPaper.containsKey(row.paper)) {
                    retiredByPaper.put(row.paper, new ArrayList<Question>());
                }
                retiredByPaper.get(row.paper).add(row);
            }
            if (row.isMock()) {
                continue;
            }
            if (row.hasOptions()) {
                questions.add(row);
                index(row);
            } else {
                flashcards.add(row);
            }
        }
        all = Collections.unmodifiableList(questions);
        cards = Collections.unmodifiableList(flashcards);
        for (Paper paper : papers) {
            this.papers.put(paper.id, paper);
        }
    }

    private void index(final Question question) {
        Map<String, List<Question>> topics = byTopic.get(question.subjectCode);
        if (topics == null) {
            topics = new LinkedHashMap<>();
            byTopic.put(question.subjectCode, topics);
        }
        List<Question> questions = topics.get(question.topic);
        if (questions == null) {
            questions = new ArrayList<>();
            topics.put(question.topic, questions);
        }
        questions.add(question);
    }

    /**
     * Returns every question with options, those of past-paper tests included.
     *
     * @return Questions in bank order, without the flashcards and the mock questions
     */
    public List<Question> all() {
        return all;
    }

    /**
     * Returns the revision flashcards.
     *
     * @return Cards in the order they should be introduced
     */
    public List<Question> cards() {
        return cards;
    }

    public Question byId(final String id) {
        return byId.get(id);
    }

    /**
     * Returns the subjects of an exam that already have questions.
     *
     * @param exam The learner's exam choice, see {@link Subjects#codes}
     * @return Subject codes in the order of the exam papers
     */
    public List<String> subjects(final String exam) {
        List<String> codes = new ArrayList<>();
        for (String code : Subjects.codes(exam)) {
            if (byTopic.containsKey(code)) {
                codes.add(code);
            }
        }
        return codes;
    }

    public List<Question> bySubject(final String code) {
        return byTopics(code, topics(code));
    }

    /**
     * Returns the topics of a subject.
     *
     * @param code Subject code
     * @return Topic names in syllabus order; empty for a subject without questions
     */
    public List<String> topics(final String code) {
        Map<String, List<Question>> topics = byTopic.get(code);
        return topics == null ? Collections.<String>emptyList() : new ArrayList<>(topics.keySet());
    }

    public List<Question> byTopic(final String code, final String topic) {
        return byTopics(code, Collections.singletonList(topic));
    }

    /**
     * Returns the questions of several topics of one subject.
     *
     * @param code   Subject code
     * @param topics Topic names; unknown ones are skipped
     * @return Questions topic by topic, each once
     */
    public List<Question> byTopics(final String code, final List<String> topics) {
        Map<String, List<Question>> known = byTopic.get(code);
        LinkedHashSet<Question> questions = new LinkedHashSet<>();
        for (String topic : topics) {
            if (known != null && known.containsKey(topic)) {
                questions.addAll(known.get(topic));
            }
        }
        return Collections.unmodifiableList(new ArrayList<>(questions));
    }

    /**
     * Returns the tests of an exam.
     *
     * @param exam The learner's exam choice
     * @return Tests, newest paper first
     */
    public List<Paper> papers(final String exam) {
        List<Paper> chosen = new ArrayList<>();
        for (Paper paper : papers.values()) {
            if (paper.isFor(exam)) {
                chosen.add(paper);
            }
        }
        return chosen;
    }

    public Paper paper(final String id) {
        return papers.get(id);
    }

    /**
     * Returns the questions of a test as they were when an attempt was made, so that a saved attempt is always
     * scored and shown against the questions it answered, even after some were replaced in the paper.
     *
     * <p>An attempt saved since app 2.1 lists its question ids: each place takes that question, or the paper's
     * current one if the id is unknown. An older attempt lists none; it was made before any replacement, so each
     * place takes the first question retired from it, or the current one if none was retired.
     *
     * @param paperId     Id of the test
     * @param questionIds Ids saved with the attempt, place by place; empty for an attempt saved before app 2.1
     * @return Questions in paper order; empty when the test is unknown
     */
    public List<Question> asTaken(final String paperId, final String[] questionIds) {
        Paper paper = papers.get(paperId);
        if (paper == null) {
            return Collections.emptyList();
        }
        List<Question> questions = new ArrayList<>(paper.questions);
        if (questionIds.length == questions.size()) {
            for (int place = 0; place < questionIds.length; place++) {
                Question answered = byId.get(questionIds[place]);
                if (answered != null) {
                    questions.set(place, answered);
                }
            }
            return questions;
        }
        if (retiredByPaper.containsKey(paperId)) {
            Set<Integer> restored = new HashSet<>();
            for (Question retired : retiredByPaper.get(paperId)) {
                int place = retired.number - 1;
                if (place >= 0 && place < questions.size() && restored.add(place)) {
                    questions.set(place, retired);
                }
            }
        }
        return questions;
    }

    /**
     * Returns the other paper of the same mock, so that both can be scored together as in the exam.
     *
     * @param paper A test
     * @param exam  {@link Subjects#PROGRAMMER} or {@link Subjects#ACP}
     * @return Paper II of that exam for a Paper I, Paper I for a Paper II of that exam; null for any other test
     */
    public Paper mockPartner(final Paper paper, final String exam) {
        if (!paper.isMock() || !paper.isFor(exam)) {
            return null;
        }
        Paper partner = papers.get(paper.mockPartnerId(exam));
        return partner != null && partner.isFor(exam) ? partner : null;
    }
}
