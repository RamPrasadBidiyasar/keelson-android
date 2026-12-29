package com.keelson.app.exam;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MockSessionTest {

    private static final long MINUTE = 60_000;

    @Test
    public void timeRunsOnlyWhileTheTestIsOpen() {
        MockSession session = new MockSession("x.DB", 30, 36, MockSession.MODE_APP);
        session.resume(0);
        session.pause(10 * MINUTE);
        session.resume(500 * MINUTE);
        assertEquals(24 * MINUTE, session.remainingMs(502 * MINUTE));
        assertEquals(0, session.remainingMs(600 * MINUTE));
    }

    @Test
    public void extraMinutesFollowThePapersOwnTime() {
        MockSession session = new MockSession("mock_p1_01", 100, 120, MockSession.MODE_APP);
        session.resume(0);
        assertEquals(130 * MINUTE, session.remainingWithExtraMs(0, 10));
        assertEquals(0, session.remainingMs(125 * MINUTE));
        assertEquals(5 * MINUTE, session.remainingWithExtraMs(125 * MINUTE, 10));
        assertEquals(0, session.remainingWithExtraMs(131 * MINUTE, 10));
    }

    @Test
    public void survivesSavingAndLoading() {
        MockSession session = new MockSession("prog_2024_p1.DB", 4, 5, MockSession.MODE_OMR);
        session.answers[1] = Scoring.NOT_ATTEMPTED;
        session.marked[2] = true;
        session.secs[3] = 44;
        session.resume(0);
        session.pause(3 * MINUTE);
        MockSession loaded = MockSession.decode(session.encode());
        assertEquals("prog_2024_p1.DB", loaded.paper);
        assertEquals(MockSession.MODE_OMR, loaded.mode);
        assertArrayEquals(session.answers, loaded.answers);
        assertTrue(loaded.marked[2]);
        assertEquals(44, loaded.secs[3]);
        assertEquals(2 * MINUTE, loaded.remainingMs(0));
        assertFalse(loaded.submitted);
    }

    @Test
    public void questionIdsSurviveSavingAndLoading() {
        MockSession session = new MockSession("mock_p1_01", 2, 120, MockSession.MODE_APP);
        session.questionIds = new String[] {"mre-058", "mna-046"};
        MockSession loaded = MockSession.decode(session.encode());
        assertArrayEquals(new String[] {"mre-058", "mna-046"}, loaded.questionIds);
    }

    @Test
    public void anAttemptSavedBeforeQuestionIdsKeepsItsLine() {
        String line = "mock_p1_01|omr|1|60000|5|0,-1|00|30,0|120";
        MockSession loaded = MockSession.decode(line);
        assertEquals(0, loaded.questionIds.length);
        assertEquals(line, loaded.encode());
    }

    @Test
    public void damagedTextGivesNothing() {
        assertNull(MockSession.decode("x|app|0"));
        assertNull(MockSession.decode(null));
    }

    @Test
    public void untouchedUntilAnsweredOrMarked() {
        MockSession session = new MockSession("x", 2, 3, MockSession.MODE_APP);
        assertTrue(session.untouched());
        session.answers[0] = Scoring.NOT_ATTEMPTED;
        assertFalse(session.untouched());
    }
}
