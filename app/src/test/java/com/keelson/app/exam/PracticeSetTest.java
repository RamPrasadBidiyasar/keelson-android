package com.keelson.app.exam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.keelson.app.data.Question;
import com.keelson.app.data.Questions;
import com.keelson.app.store.Progress;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class PracticeSetTest {

    private static final long NOW = 1_797_000_000_000L, DAY = 86_400_000L;

    /** Twenty practice questions and five of a test. */
    private static List<Question> pool() {
        List<Question> pool = new ArrayList<>();
        for (int index = 0; index < 20; index++) {
            pool.add(Questions.practice("p" + index, "dbms", index < 10 ? "SQL" : "Keys", 0));
        }
        for (int number = 1; number <= 5; number++) {
            pool.add(Questions.past("x.DB", number, "SQL", "0"));
        }
        return pool;
    }

    private static List<Question> build(final Progress progress, final int size, final PracticeSet.Mode mode) {
        return PracticeSet.build(pool(), progress, size, mode, 7, NOW);
    }

    @Test
    public void questionsOfATestStayHiddenUntilItIsSubmitted() {
        Progress progress = new Progress();
        assertEquals(20, PracticeSet.available(pool(), progress).size());
        MockSession session = new MockSession("x.DB", 5, 6, MockSession.MODE_APP);
        progress.mocks.put(session.paper, session);
        assertEquals(20, PracticeSet.available(pool(), progress).size());
        session.submitted = true;
        assertEquals(25, PracticeSet.available(pool(), progress).size());
    }

    @Test
    public void takingTheFullPaperAlsoOpensItsQuestions() {
        Progress progress = new Progress();
        MockSession session = new MockSession("x", 100, 120, MockSession.MODE_APP);
        session.submitted = true;
        progress.mocks.put(session.paper, session);
        assertEquals(25, PracticeSet.available(pool(), progress).size());
    }

    @Test
    public void pastModeShowsAllPastQuestions() {
        List<Question> set = build(new Progress(), 50, PracticeSet.Mode.PAST_ONLY);
        assertEquals(5, set.size());
        assertTrue(set.get(0).isPast());
    }

    @Test
    public void hardModeShowsOnlyTheHighestLevel() {
        assertTrue(build(new Progress(), 50, PracticeSet.Mode.HARD_ONLY).isEmpty());
        Progress progress = new Progress();
        MockSession session = new MockSession("x.DB", 5, 6, MockSession.MODE_APP);
        session.submitted = true;
        progress.mocks.put(session.paper, session);
        assertEquals(5, build(progress, 50, PracticeSet.Mode.HARD_ONLY).size());
    }

    @Test
    public void newQuestionsComeFirstThenTheWeakest() {
        Progress progress = new Progress();
        List<Question> pool = pool();
        for (int index = 0; index < 18; index++) {
            progress.record(pool.get(index), index == 3 ? 1 : 0, NOW, 0);
        }
        List<Question> set = build(progress, 3, PracticeSet.Mode.NEW_FIRST);
        assertFalse(progress.attempts.containsKey(set.get(0).id));
        assertFalse(progress.attempts.containsKey(set.get(1).id));
        assertEquals("p3", set.get(2).id);
    }

    @Test
    public void wrongModeShowsMistakesOnTheDayTheyReturn() {
        Progress progress = new Progress();
        progress.record(pool().get(4), 2, NOW - DAY, 0);
        progress.record(pool().get(5), 2, NOW, 0);
        List<Question> set = build(progress, 10, PracticeSet.Mode.WRONG_ONLY);
        assertEquals(1, set.size());
        assertEquals("p4", set.get(0).id);
    }

    @Test
    public void masteryLeavesOutHiddenQuestions() {
        Progress progress = new Progress();
        for (Question question : pool().subList(0, 20)) {
            progress.record(question, 0, NOW, 0);
        }
        assertEquals(1f, PracticeSet.mastery(pool(), progress), 0);
    }
}
