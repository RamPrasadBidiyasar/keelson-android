package com.keelson.app.exam;

import com.keelson.app.data.Bank;
import com.keelson.app.data.NotesIndex;
import com.keelson.app.data.Question;
import com.keelson.app.data.Subjects;
import com.keelson.app.store.Progress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Where each subject stands and what to study next.
 *
 * <p>First comes the chapter the learner is in, as "continue watching" does: read it to the end, then answer each of its
 * questions once, then go on to the next chapter of that subject. A topic that several chapters teach is practised after
 * the last of them. When the subject has no chapter or question left, the subjects follow by priority.
 *
 * <p>A subject's priority is its share of the 200 exam questions times what is left to do: the part of its practisable
 * questions not yet answered, plus, once it has 10+ answers under 60% right, how far it is below 60%. Its step is its first
 * chapter not yet read or not yet practised; else a topic already started and not finished (the one being practised last,
 * else the one closest to done), so the suggestion does not jump after every answer; else its topic with the fewest
 * questions answered (then the lowest accuracy).
 */
public final class StudyGuide {
    private StudyGuide() {}

    static final int WEAK_MIN_TRIES = 10;
    static final double WEAK_BELOW = .6;

    /** One subject's preparation. */
    public static final class SubjectState {
        public final String code;
        /** Practisable questions, answered at least once, right and total answers, notes chapters and those read. */
        public final int mcqs, seen, right, tries, chapters, chaptersRead;
        /** About how many of the 200 exam questions come from it. */
        public final int share;

        SubjectState(String code, int mcqs, int seen, int right, int tries, int chapters, int chaptersRead, int share) {
            this.code = code;
            this.mcqs = mcqs;
            this.seen = seen;
            this.right = right;
            this.tries = tries;
            this.chapters = chapters;
            this.chaptersRead = chaptersRead;
            this.share = share;
        }

        public int seenPercent() {
            return mcqs == 0 ? 0 : (int) Math.floor(seen * 100.0 / mcqs);
        }

        /** "78%" or "—". */
        public String accuracy() {
            return Stats.accuracy(right, tries);
        }

        double priority() {
            double left = mcqs == 0 ? 0 : 1 - seen / (double) mcqs;
            double acc = tries == 0 ? 1 : right / (double) tries;
            double weak = tries >= WEAK_MIN_TRIES && acc < WEAK_BELOW ? WEAK_BELOW - acc : 0;
            return Math.max(1, share) * (left + weak);
        }
    }

    /** A suggested next step: read {@link #chapter}, or practise {@link #topics}. */
    public static final class Step {
        public final String subject;
        /** The notes chapter to read or whose questions to answer; null for a topic that belongs to no chapter step. */
        public final NotesIndex.Chapter chapter;
        /** Topics to practise, empty for a chapter to read. */
        public final List<String> topics;
        /** Practisable questions of {@link #topics}; for a chapter to read, those that follow it. */
        public final int questions;
        /** Those of {@link #questions} answered at least once. */
        public final int answered;
        /** Percent of the chapter read, 0 without a chapter. */
        public final int percentRead;
        /** Whether this goes on from the chapter opened last, rather than being the subject with the highest priority. */
        public final boolean isCurrent;
        public final SubjectState state;

        Step(final SubjectState state, final NotesIndex.Chapter chapter, final List<String> topics, final int[] counts,
             final int percentRead, final boolean isCurrent) {
            this.subject = state.code;
            this.state = state;
            this.chapter = chapter;
            this.topics = topics;
            this.answered = counts[0];
            this.questions = counts[1];
            this.percentRead = percentRead;
            this.isCurrent = isCurrent;
        }

        public boolean isReading() {
            return topics.isEmpty();
        }
    }

    /** A practice topic opened last that still has questions not yet answered. */
    public static final class Resume {
        /** Subject code, and the topic or an empty string for the whole subject. */
        public final String subject, topic;
        /** Questions not yet answered. */
        public final int left;

        Resume(final String subject, final String topic, final int left) {
            this.subject = subject;
            this.topic = topic;
            this.left = left;
        }
    }

    public static SubjectState state(Bank bank, Progress p, NotesIndex notes, String code) {
        List<Question> qs = PracticeSet.available(bank.bySubject(code), p);
        int seen = 0, right = 0, tries = 0;
        for (Question q : qs) {
            Progress.Attempt a = p.attempts.get(q.id);
            if (a == null) continue;
            seen++;
            right += a.right;
            tries += a.tries;
        }
        int chapters = 0, read = 0;
        for (NotesIndex.Chapter c : readingChapters(notes, code)) {
            chapters++;
            if (NotesIndex.state(p.noteRead.get(c.key)) == NotesIndex.DONE) read++;
        }
        return new SubjectState(code, qs.size(), seen, right, tries, chapters, read, Subjects.examShare(code));
    }

    /** Every subject with practisable questions, biggest exam share first (paper order on ties). */
    public static List<SubjectState> subjects(Bank bank, Progress p, NotesIndex notes) {
        final List<String> board = Subjects.codes(p.exam);
        List<SubjectState> out = new ArrayList<>();
        for (String code : board) {
            SubjectState s = state(bank, p, notes, code);
            if (s.mcqs > 0) out.add(s);
        }
        Collections.sort(out, new Comparator<SubjectState>() {
            @Override
            public int compare(SubjectState a, SubjectState b) {
                if (a.share != b.share) return b.share - a.share;
                return board.indexOf(a.code) - board.indexOf(b.code);
            }
        });
        return out;
    }

    /**
     * Returns what to study next, one step for each subject.
     *
     * @param bank     Question bank
     * @param progress Learner's progress
     * @param notes    Notes chapters
     * @param count    Most steps wanted
     * @return The step that goes on from the chapter opened last, if there is one, then the other subjects with the highest
     *         priority first; subjects with nothing left to do are left out
     */
    public static List<Step> next(final Bank bank, final Progress progress, final NotesIndex notes, final int count) {
        List<SubjectState> ranked = new ArrayList<>();
        for (SubjectState state : subjects(bank, progress, notes)) {
            if (state.priority() > 0 || state.chaptersRead < state.chapters) {
                ranked.add(state);
            }
        }
        Collections.sort(ranked, new Comparator<SubjectState>() {
            @Override
            public int compare(final SubjectState first, final SubjectState second) {
                return Double.compare(second.priority(), first.priority());
            }
        });
        List<Step> steps = new ArrayList<>();
        Step current = currentStep(bank, progress, notes);
        if (current != null) {
            steps.add(current);
        }
        for (SubjectState state : ranked) {
            if (steps.size() >= count) {
                break;
            }
            if (current != null && current.subject.equals(state.code)) {
                continue;
            }
            Step step = chapterStep(bank, progress, notes, state, null);
            if (step == null) {
                step = topicStep(bank, progress, state);
            }
            if (step != null) {
                steps.add(step);
            }
        }
        return steps;
    }

    /** The step that goes on from the chapter opened last; null when there is none or its subject has nothing left. */
    private static Step currentStep(final Bank bank, final Progress progress, final NotesIndex notes) {
        NotesIndex.Chapter last = notes.byKey(progress.lastNote);
        if (last == null || !Subjects.codes(progress.exam).contains(last.subject)) {
            return null;
        }
        SubjectState state = state(bank, progress, notes, last.subject);
        if (!last.isQuick() && NotesIndex.state(progress.noteRead.get(last.key)) != NotesIndex.DONE) {
            return readingStep(bank, progress, notes, state, last, true);
        }
        return chapterStep(bank, progress, notes, state, last);
    }

    /**
     * Returns the first chapter of a subject that is not yet read, or read but with questions never answered. Chapters
     * without a bank topic (introductions) are skipped.
     *
     * @param last Chapter opened last, where the search begins before it goes round to chapter 1; null to begin at chapter 1
     * @return The step, or null when all chapters are read and practised
     */
    private static Step chapterStep(final Bank bank, final Progress progress, final NotesIndex notes, final SubjectState state,
                                    final NotesIndex.Chapter last) {
        List<NotesIndex.Chapter> chapters = readingChapters(notes, state.code);
        int start = Math.max(0, chapters.indexOf(last));
        for (int offset = 0; offset < chapters.size(); offset++) {
            NotesIndex.Chapter chapter = chapters.get((start + offset) % chapters.size());
            if (chapter.topics.isEmpty()) {
                continue;
            }
            if (NotesIndex.state(progress.noteRead.get(chapter.key)) != NotesIndex.DONE) {
                return readingStep(bank, progress, notes, state, chapter, last != null);
            }
            List<String> topics = topicsToPractise(chapters, chapter);
            int[] counts = counts(bank, progress, state.code, topics);
            if (counts[0] < counts[1]) {
                return new Step(state, chapter, topics, counts, 100, last != null);
            }
        }
        return null;
    }

    private static Step readingStep(final Bank bank, final Progress progress, final NotesIndex notes, final SubjectState state,
                                    final NotesIndex.Chapter chapter, final boolean isCurrent) {
        int[] counts = counts(bank, progress, state.code, topicsToPractise(readingChapters(notes, state.code), chapter));
        Integer read = progress.noteRead.get(chapter.key);
        return new Step(state, chapter, Collections.<String>emptyList(), counts, read == null ? 0 : read, isCurrent);
    }

    /** The topics of a chapter that no later chapter teaches too, so that they are practised once all of it is read. */
    private static List<String> topicsToPractise(final List<NotesIndex.Chapter> chapters, final NotesIndex.Chapter chapter) {
        List<String> topics = new ArrayList<>(chapter.topics);
        for (NotesIndex.Chapter other : chapters) {
            if (other.no > chapter.no) {
                topics.removeAll(other.topics);
            }
        }
        return topics;
    }

    /** Practisable questions of some topics: {answered at least once, all}. */
    private static int[] counts(final Bank bank, final Progress progress, final String subject, final List<String> topics) {
        List<Question> questions = PracticeSet.available(bank.byTopics(subject, topics), progress);
        int answered = 0;
        for (Question question : questions) {
            if (progress.attempts.containsKey(question.id)) {
                answered++;
            }
        }
        return new int[] {answered, questions.size()};
    }

    private static Step topicStep(Bank bank, Progress p, SubjectState s) {
        String best = null, started = null;
        double bestSeen = 2, bestAcc = 2, startedSeen = 0;
        for (String topic : bank.topics(s.code)) {
            List<Question> qs = PracticeSet.available(bank.byTopic(s.code, topic), p);
            if (qs.isEmpty()) continue;
            int seen = 0;
            for (Question q : qs) if (p.attempts.containsKey(q.id)) seen++;
            int[] at = Stats.attempts(qs, p);
            double f = seen / (double) qs.size();
            double acc = at[1] == 0 ? 1 : at[0] / (double) at[1];
            boolean current = s.code.equals(p.lastSubject) && topic.equals(p.lastTopic);
            if (seen > 0 && seen < qs.size() && (current ? 2 : f) > startedSeen) {
                started = topic;
                startedSeen = current ? 2 : f;
            }
            if (f < bestSeen || (f == bestSeen && acc < bestAcc)) {
                best = topic;
                bestSeen = f;
                bestAcc = acc;
            }
        }
        String chosen = started != null ? started : best;
        if (chosen == null) return null;
        List<String> topics = Collections.singletonList(chosen);
        return new Step(s, null, topics, counts(bank, p, s.code, topics), 0, false);
    }

    /**
     * Returns the practice to pick up again besides the steps shown.
     *
     * @param bank     Question bank
     * @param progress Learner's progress
     * @param shown    Steps already on the screen
     * @return The topic practised last, or null when all its questions were answered or a shown step already covers it
     */
    public static Resume resume(final Bank bank, final Progress progress, final List<Step> shown) {
        String subject = progress.lastSubject;
        String topic = progress.lastTopic;
        if (!Subjects.codes(progress.exam).contains(subject)) {
            return null;
        }
        for (Step step : shown) {
            if (step.subject.equals(subject) && !step.isReading() && (topic.isEmpty() || step.topics.contains(topic))) {
                return null;
            }
        }
        int[] counts = counts(bank, progress, subject, topic.isEmpty() ? bank.topics(subject) : Collections.singletonList(topic));
        return counts[0] == counts[1] ? null : new Resume(subject, topic, counts[1] - counts[0]);
    }

    /** The subject's notes chapters without the quick reference. */
    private static List<NotesIndex.Chapter> readingChapters(NotesIndex notes, String code) {
        List<NotesIndex.Chapter> out = new ArrayList<>();
        for (NotesIndex.Chapter c : notes.chapters(code)) if (!c.isQuick()) out.add(c);
        return out;
    }
}
