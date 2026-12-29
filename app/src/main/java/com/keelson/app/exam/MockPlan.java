package com.keelson.app.exam;

import com.keelson.app.data.Bank;
import com.keelson.app.data.Paper;
import com.keelson.app.store.Progress;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The days of the mocks still to be taken, worked out again from what was taken so far.
 *
 * <p>While the learner is on schedule, to within a day, every mock keeps its usual date of {@link Plan}. Otherwise the
 * mocks left are spread evenly up to the last mock day. A missed mock is due today and the others
 * close up; a mock taken early gives the others wider gaps. Two mocks never share a day: when the time is too short they
 * run into the revision phase, up to {@link #FREE_DAYS} days before the exam, and those that still do not fit get no
 * date. Nothing is saved, so the dates also follow a changed exam date.
 */
public final class MockPlan {
    /** Days before the exam that are kept free of mocks. */
    static final int FREE_DAYS = 7;

    private final Map<Integer, List<Paper>> papersByMock = new TreeMap<>();
    private final Map<Integer, LocalDate> dates = new HashMap<>();
    private int nextNumber;
    private LocalDate missedDate;

    /**
     * Works out the dates.
     *
     * @param bank     Bank with the mock papers
     * @param progress Learner's progress; its exam choice decides which papers belong to a mock
     * @param today    Current date
     */
    public MockPlan(final Bank bank, final Progress progress, final LocalDate today) {
        for (Paper paper : bank.papers(progress.exam)) {
            if (paper.isMock()) {
                if (!papersByMock.containsKey(paper.mockNumber())) {
                    papersByMock.put(paper.mockNumber(), new ArrayList<Paper>());
                }
                papersByMock.get(paper.mockNumber()).add(paper);
            }
        }
        List<Integer> left = new ArrayList<>();
        LocalDate lastTaken = null;
        for (Map.Entry<Integer, List<Paper>> mock : papersByMock.entrySet()) {
            LocalDate taken = takenOn(mock.getValue(), progress);
            if (taken == null) {
                left.add(mock.getKey());
            } else if (lastTaken == null || taken.isAfter(lastTaken)) {
                lastTaken = taken;
            }
        }
        if (!left.isEmpty()) {
            nextNumber = left.get(0);
            spread(left, progress.plan(), lastTaken, today);
        }
    }

    /**
     * Returns the day a mock was finished.
     *
     * @return Day of the last paper handed in, or null while a paper is missing
     */
    private static LocalDate takenOn(final List<Paper> papers, final Progress progress) {
        long finishedAt = 0;
        for (Paper paper : papers) {
            MockSession session = progress.mocks.get(paper.id);
            if (session == null || !session.submitted) {
                return null;
            }
            finishedAt = Math.max(finishedAt, session.submittedAt);
        }
        return Instant.ofEpochMilli(finishedAt).atZone(progress.zone).toLocalDate();
    }

    private void spread(final List<Integer> left, final Plan plan, final LocalDate lastTaken, final LocalDate today) {
        LocalDate lastMockDay = plan.mockDate(Plan.MOCKS);
        LocalDate first = plan.phaseStart(2);
        if (lastTaken != null) {
            LocalDate following = lastTaken.plusDays(Math.max(1, ChronoUnit.DAYS.between(lastTaken, lastMockDay) / left.size()));
            first = following.isAfter(first) ? following : first;
        }
        LocalDate usual = plan.mockDate(left.get(0));
        if (Math.abs(ChronoUnit.DAYS.between(first, usual)) <= 1 && !usual.isBefore(today)) {
            for (int number : left) {
                dates.put(number, plan.mockDate(number));
            }
            return;
        }
        if (first.isBefore(today)) {
            missedDate = first;
            first = today;
        }
        int gaps = left.size() - 1;
        long days = Math.max(gaps, ChronoUnit.DAYS.between(first, lastMockDay));
        LocalDate lastAllowed = plan.exam.minusDays(FREE_DAYS);
        for (int index = 0; index <= gaps; index++) {
            LocalDate date = index == 0 ? first : first.plusDays(index * days / gaps);
            if (!date.isAfter(lastAllowed)) {
                dates.put(left.get(index), date);
            }
        }
    }

    /**
     * Returns the papers of each mock of the chosen exam.
     *
     * @return Papers by mock number, both in their usual order
     */
    public Map<Integer, List<Paper>> papersByMock() {
        return papersByMock;
    }

    /**
     * Returns the first mock not finished yet.
     *
     * @return 1 to {@link Plan#MOCKS}, or 0 when all are finished
     */
    public int nextNumber() {
        return nextNumber;
    }

    /**
     * Returns the day planned for a mock.
     *
     * @param number Number of the mock
     * @return The date, today for a missed one; null when the mock is finished or no longer fits before the exam
     */
    public LocalDate date(final int number) {
        return dates.get(number);
    }

    /**
     * Returns the day on which the next mock should have been taken.
     *
     * @return The date, or null when the next mock is not late
     */
    public LocalDate missedDate() {
        return missedDate;
    }
}
