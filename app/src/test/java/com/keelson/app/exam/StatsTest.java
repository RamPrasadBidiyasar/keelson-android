package com.keelson.app.exam;

import static org.junit.Assert.assertEquals;

import com.keelson.app.data.Questions;
import org.junit.Test;

public class StatsTest {
    @Test
    public void noAttemptsIsDash() {
        assertEquals("—", Stats.accuracy(0, 0));
    }

    @Test
    public void roundsToWholePercent() {
        assertEquals("78%", Stats.accuracy(78, 100));
        assertEquals("67%", Stats.accuracy(2, 3));
        assertEquals("100%", Stats.accuracy(5, 5));
    }

    @Test
    public void attemptsAddUpOverQuestions() {
        com.keelson.app.store.Progress p = new com.keelson.app.store.Progress();
        java.util.List<com.keelson.app.data.Question> qs = java.util.Arrays.asList(Questions.practice("1", "dbms", "SQL", 0),
                Questions.practice("2", "dbms", "SQL", 0), Questions.practice("3", "dbms", "SQL", 0));
        p.record(qs.get(0), 0, 0, 0);
        p.record(qs.get(0), 1, 0, 0);
        p.record(qs.get(1), 0, 0, 0);
        org.junit.Assert.assertArrayEquals(new int[]{2, 3}, Stats.attempts(qs, p));
        org.junit.Assert.assertArrayEquals(new int[]{0, 0}, Stats.attempts(java.util.Collections.<com.keelson.app.data.Question>emptyList(), p));
    }

    @Test
    public void solvedCountsOnlyTheGivenQuestionsOnce() {
        com.keelson.app.store.Progress p = new com.keelson.app.store.Progress();
        java.util.List<com.keelson.app.data.Question> bank = java.util.Arrays.asList(Questions.practice("1", "dbms", "SQL", 0),
                Questions.practice("2", "dbms", "SQL", 0));
        p.record(bank.get(0), 0, 0, 0);
        p.record(bank.get(0), 1, 0, 0);
        p.record(Questions.practice("mock-only", "dbms", "SQL", 0), 0, 0, 0);
        assertEquals(1, Stats.solved(bank, p));
    }

    @Test
    public void percentShowsDashBeforeAnyAttempt() {
        assertEquals("—", Stats.percentOrDash(0, 0));
        assertEquals("0%", Stats.percentOrDash(0, 4));
        assertEquals("45%", Stats.percentOrDash(45, 3));
    }
}
