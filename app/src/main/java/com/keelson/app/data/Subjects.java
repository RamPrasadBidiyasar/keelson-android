package com.keelson.app.data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The subjects of the Programmer and Analyst-cum-Programmer (ACP) exams, with their names and question counts.
 *
 * <p>Both exams share Paper I. In Paper II, software engineering is shared; the other half is programming for the
 * Programmer exam and project management for the ACP exam.
 */
public final class Subjects {

    /** Exam choices, as saved in the learner's progress. */
    public static final String BOTH = "both", PROGRAMMER = "programmer", ACP = "acp";

    private static final Map<String, Subject> BY_CODE = new LinkedHashMap<>();

    static {
        BY_CODE.put("dbms", new Subject("DBMS", "Database management systems", 30, BOTH));
        BY_CODE.put("net", new Subject("Networks", "Data communication and networks", 30, BOTH));
        BY_CODE.put("sad", new Subject("System analysis", "System analysis and software engineering", 50, BOTH));
        BY_CODE.put("prog", new Subject("Programming", "Programming, Java and .NET", 50, PROGRAMMER));
        BY_CODE.put("spm", new Subject("Project mgmt.", "Software project management", 50, ACP));
        BY_CODE.put("reason", new Subject("Reasoning", "Reasoning and numerical ability", 15, BOTH));
        BY_CODE.put("gk", new Subject("GK", "General knowledge", 25, BOTH));
    }

    private Subjects() {
    }

    private static final class Subject {
        final String label, name, exam;
        final int examShare;

        Subject(final String label, final String name, final int examShare, final String exam) {
            this.label = label;
            this.name = name;
            this.examShare = examShare;
            this.exam = exam;
        }
    }

    /**
     * Returns the subjects of an exam.
     *
     * @param exam {@link #BOTH}, {@link #PROGRAMMER} or {@link #ACP}
     * @return Subject codes in the order of the exam papers, technical subjects first
     */
    public static List<String> codes(final String exam) {
        List<String> codes = new ArrayList<>();
        for (Map.Entry<String, Subject> entry : BY_CODE.entrySet()) {
            String subjectExam = entry.getValue().exam;
            if (BOTH.equals(exam) || BOTH.equals(subjectExam) || subjectExam.equals(exam)) {
                codes.add(entry.getKey());
            }
        }
        return codes;
    }

    /**
     * Returns about how many of the 200 questions of an exam come from a subject.
     *
     * @param code Subject code
     * @return Question count, or 0 for an unknown code
     */
    public static int examShare(final String code) {
        Subject subject = BY_CODE.get(code);
        return subject == null ? 0 : subject.examShare;
    }

    /**
     * Returns the short name used on chips and tags.
     *
     * @param code Subject code
     * @return Name such as "DBMS", or an empty string for an unknown code
     */
    public static String label(final String code) {
        Subject subject = BY_CODE.get(code);
        return subject == null ? "" : subject.label;
    }

    /**
     * Returns the full name used in lists and headings.
     *
     * @param code Subject code
     * @return Name such as "Database management systems", or an empty string for an unknown code
     */
    public static String name(final String code) {
        Subject subject = BY_CODE.get(code);
        return subject == null ? "" : subject.name;
    }
}
