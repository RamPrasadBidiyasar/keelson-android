package com.keelson.app.exam;

import com.keelson.app.data.Format;
import com.keelson.app.data.Question;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Numbers behind a test's result screen: hurried answers, time and weak spots for each part of the paper. The parts are
 * the subjects of a full paper, or the topics when the test has only one subject.
 */
public final class MockInsights {

    private final List<Question> questions;
    private final MockSession session;
    private final boolean partsAreTopics;
    /** Tally of each part, in paper order. */
    public final Map<String, Scoring.Tally> parts;
    public final Scoring.Result result;

    public MockInsights(final List<Question> questions, final MockSession session) {
        this.questions = questions;
        this.session = session;
        result = Scoring.score(questions, session.answers);
        partsAreTopics = result.perSubject.size() == 1;
        parts = partsAreTopics ? result.perTopic : result.perSubject;
    }

    /**
     * Tells what the keys of {@link #parts} are.
     *
     * @return True for topic names, false for subject codes
     */
    public boolean partsAreTopics() {
        return partsAreTopics;
    }

    private String partOf(final Question question) {
        return partsAreTopics ? question.topic : question.subjectCode;
    }

    /**
     * Counts answers given so fast that the question was hardly read.
     *
     * @param underSeconds Time limit for a hurried answer
     * @return Two numbers: hurried answers, and how many of them were wrong
     */
    public int[] hurriedAnswers(final int underSeconds) {
        int hurried = 0, wrong = 0;
        for (int index = 0; index < questions.size(); index++) {
            Scoring.Outcome outcome = Scoring.outcome(questions.get(index), session.answers[index]);
            boolean answered = outcome == Scoring.Outcome.RIGHT || outcome == Scoring.Outcome.WRONG;
            if (answered && session.secs[index] < underSeconds) {
                hurried++;
                if (outcome == Scoring.Outcome.WRONG) {
                    wrong++;
                }
            }
        }
        return new int[]{hurried, wrong};
    }

    /**
     * Returns the time spent on each part.
     *
     * @return Seconds by part, in paper order
     */
    public Map<String, Integer> secondsByPart() {
        Map<String, Integer> seconds = new LinkedHashMap<>();
        for (int index = 0; index < questions.size(); index++) {
            String part = partOf(questions.get(index));
            Integer before = seconds.get(part);
            seconds.put(part, (before == null ? 0 : before) + session.secs[index]);
        }
        return seconds;
    }

    /**
     * Returns the part that took the most time for each question.
     *
     * @return Key of {@link #parts}, or null when no time was recorded
     */
    public String slowestPart() {
        String slowest = null;
        double mostPerQuestion = 0;
        for (Map.Entry<String, Integer> entry : secondsByPart().entrySet()) {
            double perQuestion = entry.getValue() / (double) parts.get(entry.getKey()).questions();
            if (perQuestion > mostPerQuestion) {
                mostPerQuestion = perQuestion;
                slowest = entry.getKey();
            }
        }
        return slowest;
    }

    /**
     * Returns the parts with the lowest share of marks.
     *
     * @param count Greatest number of parts to return
     * @return Keys of {@link #parts} that lost marks, weakest first
     */
    public List<String> weakestParts(final int count) {
        List<String> weakest = new ArrayList<>();
        for (Map.Entry<String, Scoring.Tally> entry : parts.entrySet()) {
            if (entry.getValue().right < entry.getValue().questions()) {
                weakest.add(entry.getKey());
            }
        }
        Collections.sort(weakest, new Comparator<String>() {
            @Override
            public int compare(final String first, final String second) {
                return Double.compare(parts.get(first).percent(), parts.get(second).percent());
            }
        });
        return weakest.subList(0, Math.min(count, weakest.size()));
    }

    /**
     * Returns how each type of question went.
     *
     * @return For each format with answers: how many were right and how many were answered
     */
    public Map<Format, int[]> byFormat() {
        Map<Format, int[]> counts = new LinkedHashMap<>();
        for (int index = 0; index < questions.size(); index++) {
            Question question = questions.get(index);
            Scoring.Outcome outcome = Scoring.outcome(question, session.answers[index]);
            if (outcome == Scoring.Outcome.RIGHT || outcome == Scoring.Outcome.WRONG) {
                if (!counts.containsKey(question.format)) {
                    counts.put(question.format, new int[2]);
                }
                counts.get(question.format)[0] += outcome == Scoring.Outcome.RIGHT ? 1 : 0;
                counts.get(question.format)[1]++;
            }
        }
        return counts;
    }
}
