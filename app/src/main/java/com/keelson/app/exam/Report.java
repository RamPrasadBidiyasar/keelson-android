package com.keelson.app.exam;

import com.keelson.app.data.Bank;
import com.keelson.app.data.Format;
import com.keelson.app.data.NotesIndex;
import com.keelson.app.data.Paper;
import com.keelson.app.data.Question;
import com.keelson.app.data.Subjects;
import com.keelson.app.sched.Ladder;
import com.keelson.app.store.Progress;
import com.keelson.app.store.ProgressCodec;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The progress report shared from Settings: a readable summary first (days, subjects, topics, formats, mocks,
 * weak spots, notes), then the raw progress data, so the whole state can be analysed later.
 */
public final class Report {
    private Report() {}

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US);
    /** Marks the start of the raw data; everything after this line is {@link ProgressCodec} output. */
    public static final String RAW_MARK = "=== RAW DATA (progress file, for analysis) ===";

    /** File name for a report made at {@code now}, e.g. "Keelson-report-2026-12-22.txt". */
    public static String fileName(Progress p, long now) {
        return "Keelson-report-" + DAY.format(Instant.ofEpochMilli(now).atZone(p.zone)) + ".txt";
    }

    /** A few lines for the message body that goes with the file. */
    public static String brief(Bank bank, Progress p, long now) {
        int[] t = totals(bank.all(), p);
        StringBuilder b = new StringBuilder();
        b.append("Keelson report, ").append(STAMP.format(Instant.ofEpochMilli(now).atZone(p.zone))).append('\n');
        b.append("Questions solved: ").append(t[0]).append(" · accuracy: ").append(Stats.accuracy(t[2], t[1]));
        b.append(" · tests: ").append(p.mocksDone()).append(" / ").append(bank.papers(p.exam).size());
        return b.toString();
    }

    /** {questions answered at least once, all answers, right answers, questions whose last answer was right}. */
    static int[] totals(List<Question> qs, Progress p) {
        int[] t = new int[4];
        for (Question q : qs) {
            Progress.Attempt a = p.attempts.get(q.id);
            if (a == null) continue;
            t[0]++;
            t[1] += a.tries;
            t[2] += a.right;
            if (a.lastRight) t[3]++;
        }
        return t;
    }

    public static String build(Bank bank, Progress p, NotesIndex notes, long now) {
        StringBuilder b = new StringBuilder(64 * 1024);
        LocalDate today = Instant.ofEpochMilli(now).atZone(p.zone).toLocalDate();
        long todayDay = today.toEpochDay();
        List<Question> mcqs = bank.all();

        b.append("Keelson: progress report\n");
        b.append("Made: ").append(STAMP.format(Instant.ofEpochMilli(now).atZone(p.zone)));
        b.append(" · exam: ").append(p.examDate).append(p.examDateSet ? "" : " (expected)").append(" · preparing for: ").append(p.exam).append(" · days to exam: ").append(p.plan().daysLeft(today));
        b.append(" · bank: ").append(bank.all().size()).append(" questions, ").append(bank.papers(p.exam).size()).append(" tests\n\n");

        summary(b, bank, p, notes, mcqs, todayDay, now);
        days(b, p);
        subjects(b, bank, p);
        topics(b, bank, p);
        formats(b, mcqs, p);
        mocks(b, bank, p, now);
        weakTopics(b, bank, p);
        missed(b, bank, p);
        notesRead(b, p, notes);

        b.append('\n').append(RAW_MARK).append('\n');
        b.append(ProgressCodec.encode(p));
        return b.toString();
    }

    private static void summary(StringBuilder b, Bank bank, Progress p, NotesIndex notes, List<Question> mcqs,
                                long today, long now) {
        int[] t = totals(mcqs, p);
        int always = 0, mixed = 0, never = 0;
        for (Question q : mcqs) {
            Progress.Attempt a = p.attempts.get(q.id);
            if (a == null) continue;
            if (a.right == a.tries) always++;
            else if (a.right == 0) never++;
            else mixed++;
        }
        int secs = 0, practised = 0, met = 0;
        for (Map.Entry<Long, Progress.Day> e : p.days.entrySet()) {
            secs += e.getValue().secs;
            if (e.getValue().done > 0) practised++;
            if (p.goalMet(e.getKey())) met++;
        }
        int[] rungs = new int[Ladder.MASTERED + 1];
        for (Ladder.Card c : p.revision.values()) rungs[Math.min(Ladder.MASTERED, Math.max(0, c.step))]++;

        b.append("== SUMMARY ==\n");
        b.append("MCQs answered at least once: ").append(t[0]).append(" of ").append(mcqs.size())
                .append(" (").append(Stats.accuracy(t[0], mcqs.size())).append(" of the bank)\n");
        b.append("All answers: ").append(t[1]).append(" · right: ").append(t[2])
                .append(" · accuracy over all answers: ").append(Stats.accuracy(t[2], t[1])).append('\n');
        b.append("Last answer right: ").append(t[3]).append(" of ").append(t[0])
                .append(" (").append(Stats.accuracy(t[3], t[0])).append(")\n");
        b.append("Always right: ").append(always).append(" · right some times: ").append(mixed)
                .append(" · never right yet: ").append(never).append('\n');
        b.append("Days practised: ").append(practised).append(" · days goal met: ").append(met)
                .append(" · time: ").append(secs / 3600).append(" h ").append(secs / 60 % 60).append(" min");
        b.append(" · per practised day: ").append(practised == 0 ? 0 : secs / 60 / practised).append(" min\n");
        b.append("Streak now: ").append(p.streak(today)).append(" · longest: ").append(ProgressStats.longestStreak(p))
                .append(" · daily goal: ").append(Plan.clampGoal(p.goal)).append(p.goalCustom ? " (set by hand)" : " (automatic)")
                .append(" · XP: ").append(p.totalXp()).append('\n');
        b.append("Revision cards: ").append(p.revision.size()).append(" · due today: ").append(p.dueRevision(now).size())
                .append(" · by rung (1d/3d/7d/21d/mastered): ");
        for (int i = 0; i < rungs.length; i++) b.append(i == 0 ? "" : "/").append(rungs[i]);
        b.append('\n');
        b.append("Tests submitted: ").append(p.mocksDone()).append(" of ").append(bank.papers(p.exam).size()).append('\n');
        int done = 0, started = 0, total = 0;
        if (notes != null) {
            for (String code : notes.subjects()) {
                for (NotesIndex.Chapter c : notes.chapters(code)) {
                    total++;
                    int s = NotesIndex.state(p.noteRead.get(c.key));
                    if (s == NotesIndex.DONE) done++;
                    else if (s == NotesIndex.MID) started++;
                }
            }
        }
        b.append("Notes chapters: read ").append(done).append(" · started ").append(started).append(" · of ").append(total).append('\n');
        b.append("Settings: look ").append(p.theme).append(" / ").append(p.colours).append(" · mock mode ").append(p.mockMode)
                .append(" · reminders ").append(p.remind ? "on" : "off").append('\n');
        b.append('\n');
    }

    private static void days(StringBuilder b, Progress p) {
        b.append("== DAY BY DAY ==\n");
        b.append("date | done | answered | right | accuracy | minutes | goal | goal met\n");
        for (Map.Entry<Long, Progress.Day> e : p.days.entrySet()) {
            Progress.Day d = e.getValue();
            if (d.done == 0 && d.secs == 0) continue;
            int answered = d.answered();
            b.append(DAY.format(LocalDate.ofEpochDay(e.getKey()))).append(" | ").append(d.done).append(" | ").append(answered)
                    .append(" | ").append(d.right).append(" | ").append(Stats.accuracy(d.right, answered))
                    .append(" | ").append(d.minutes()).append(" | ").append(d.goal == 0 ? "-" : String.valueOf(d.goal))
                    .append(" | ").append(p.goalMet(e.getKey()) ? "yes" : "no").append('\n');
        }
        b.append('\n');
    }

    private static void subjects(StringBuilder b, Bank bank, Progress p) {
        b.append("== SUBJECTS ==\n");
        b.append("subject | exam Qs | bank MCQs | answered | coverage | answers | accuracy | last answer right\n");
        for (String code : Subjects.codes(p.exam)) {
            List<Question> qs = bank.bySubject(code);
            int[] t = totals(qs, p);
            b.append(Subjects.name(code)).append(" (").append(code).append(") | ").append(Subjects.examShare(code))
                    .append(" | ").append(qs.size()).append(" | ").append(t[0]).append(" | ").append(Stats.accuracy(t[0], qs.size()))
                    .append(" | ").append(t[1]).append(" | ").append(Stats.accuracy(t[2], t[1]))
                    .append(" | ").append(Stats.accuracy(t[3], t[0])).append('\n');
        }
        b.append('\n');
    }

    private static void topics(StringBuilder b, Bank bank, Progress p) {
        b.append("== TOPICS ==\n");
        b.append("topic | bank MCQs | answered | answers | accuracy\n");
        for (String code : Subjects.codes(p.exam)) {
            b.append("-- ").append(Subjects.name(code)).append('\n');
            for (String topic : bank.topics(code)) {
                List<Question> qs = bank.byTopic(code, topic);
                int[] t = totals(qs, p);
                b.append(topic).append(" | ").append(qs.size()).append(" | ").append(t[0]).append(" | ").append(t[1])
                        .append(" | ").append(Stats.accuracy(t[2], t[1])).append('\n');
            }
        }
        b.append('\n');
    }

    private static void formats(StringBuilder b, List<Question> mcqs, Progress p) {
        EnumMap<Format, List<Question>> by = new EnumMap<>(Format.class);
        for (Question q : mcqs) {
            List<Question> l = by.get(q.format);
            if (l == null) by.put(q.format, l = new ArrayList<>());
            l.add(q);
        }
        b.append("== QUESTION FORMATS ==\n");
        b.append("format | bank MCQs | answered | answers | accuracy\n");
        for (Map.Entry<Format, List<Question>> e : by.entrySet()) {
            int[] t = totals(e.getValue(), p);
            b.append(e.getKey().name().toLowerCase(Locale.US)).append(" | ").append(e.getValue().size()).append(" | ").append(t[0])
                    .append(" | ").append(t[1]).append(" | ").append(Stats.accuracy(t[2], t[1])).append('\n');
        }
        b.append('\n');
    }

    private static void mocks(StringBuilder b, Bank bank, Progress p, long now) {
        b.append("== TESTS ==\n");
        boolean any = false;
        for (MockSession session : p.mocks.values()) {
            Paper paper = bank.paper(session.paper);
            List<Question> questions = bank.asTaken(session.paper, session.questionIds);
            if (paper == null || questions.size() != session.answers.length) {
                continue;
            }
            any = true;
            MockInsights insights = new MockInsights(questions, session);
            Scoring.Result r = insights.result;
            b.append(paper.title).append(session.submitted
                    ? ", submitted " + STAMP.format(Instant.ofEpochMilli(session.submittedAt).atZone(p.zone)) : ", not submitted")
                    .append(" · mode ").append(session.mode).append(" · time ").append(session.elapsed(now) / 60_000L).append(" min\n");
            b.append("  marks ").append(Scoring.marksText(r.marks())).append(" / ").append(r.questions()).append(" · right ").append(r.right)
                    .append(" · wrong ").append(r.wrong).append(" · not attempted ").append(r.notAttempted).append(" · blank ").append(r.blank).append('\n');
            b.append("  by part (right/questions):");
            for (Map.Entry<String, Scoring.Tally> part : insights.parts.entrySet()) {
                b.append(' ').append(part.getKey()).append(' ').append(part.getValue().right).append('/').append(part.getValue().questions()).append(';');
            }
            b.append("\n  by format (right/answered):");
            for (Map.Entry<Format, int[]> format : insights.byFormat().entrySet()) {
                b.append(' ').append(format.getKey().label).append(' ').append(format.getValue()[0]).append('/').append(format.getValue()[1]).append(';');
            }
            b.append('\n');
        }
        if (!any) b.append("No test started yet.\n");
        b.append('\n');
    }

    private static void weakTopics(StringBuilder b, Bank bank, Progress p) {
        List<String[]> rows = new ArrayList<>();
        final List<Double> acc = new ArrayList<>();
        for (String code : Subjects.codes(p.exam)) {
            for (String topic : bank.topics(code)) {
                int[] at = Stats.attempts(bank.byTopic(code, topic), p);
                if (at[1] < 5) continue;
                rows.add(new String[]{Subjects.name(code), topic, Stats.accuracy(at[0], at[1]), String.valueOf(at[1])});
                acc.add(at[0] / (double) at[1]);
            }
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) order.add(i);
        Collections.sort(order, new Comparator<Integer>() {
            @Override
            public int compare(Integer x, Integer y) {
                return Double.compare(acc.get(x), acc.get(y));
            }
        });
        b.append("== WEAKEST TOPICS (5+ answers) ==\n");
        b.append("subject | topic | accuracy | answers\n");
        for (int i = 0; i < order.size() && i < 20; i++) {
            String[] r = rows.get(order.get(i));
            b.append(r[0]).append(" | ").append(r[1]).append(" | ").append(r[2]).append(" | ").append(r[3]).append('\n');
        }
        if (order.isEmpty()) b.append("Not enough answers yet.\n");
        b.append('\n');
    }

    private static void missed(StringBuilder b, Bank bank, Progress p) {
        List<Question> wrong = new ArrayList<>();
        for (Question q : bank.all()) {
            Progress.Attempt a = p.attempts.get(q.id);
            if (a != null && !a.lastRight) wrong.add(q);
        }
        Collections.sort(wrong, new Comparator<Question>() {
            @Override
            public int compare(Question x, Question y) {
                Progress.Attempt a = p.attempts.get(x.id), c = p.attempts.get(y.id);
                int byWrong = Integer.compare(c.tries - c.right, a.tries - a.right);
                return byWrong != 0 ? byWrong : x.id.compareTo(y.id);
            }
        });
        b.append("== QUESTIONS STILL WRONG (last answer wrong), most missed first: ").append(wrong.size()).append(" ==\n");
        b.append("id | subject | topic | tries/right | your answer → right answer | question\n");
        for (int i = 0; i < wrong.size() && i < 60; i++) {
            Question q = wrong.get(i);
            Progress.Attempt a = p.attempts.get(q.id);
            b.append(q.id).append(" | ").append(q.subjectCode).append(" | ").append(q.topic).append(" | ").append(a.tries).append('/').append(a.right)
                    .append(" | ").append(letter(a.last)).append(" → ").append(q.rightLetters())
                    .append(" | ").append(shorten(q.text, 90)).append('\n');
        }
        b.append('\n');
    }

    private static void notesRead(StringBuilder b, Progress p, NotesIndex notes) {
        b.append("== NOTES READ ==\n");
        if (p.noteRead.isEmpty()) b.append("No notes opened yet.\n");
        List<String> keys = new ArrayList<>(p.noteRead.keySet());
        Collections.sort(keys);
        for (String k : keys) {
            NotesIndex.Chapter c = notes == null ? null : notes.byKey(k);
            b.append(k).append(" | ").append(c == null ? "" : c.title).append(" | ").append(p.noteRead.get(k)).append("%\n");
        }
    }

    static String letter(int i) {
        return i == Scoring.BLANK ? "-" : Question.letter(i);
    }

    static String shorten(String s, int max) {
        String one = s == null ? "" : s.replace('\n', ' ').replace('|', '/').trim();
        return one.length() <= max ? one : one.substring(0, max) + "…";
    }
}
