package com.keelson.app.exam;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.keelson.app.data.Format;
import com.keelson.app.data.Question;
import com.keelson.app.data.Questions;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class MockInsightsTest {

    private static final List<Question> QUESTIONS = Arrays.asList(
            Questions.practice("a", "dbms", "SQL", 0), Questions.practice("b", "dbms", "SQL", 0),
            Questions.practice("c", "dbms", "Keys", 0), Questions.practice("d", "dbms", "ER model", 0));

    private static MockInsights insights() {
        MockSession session = new MockSession("x", 4, 5, MockSession.MODE_APP);
        int[] answers = {0, 1, 2, 0}, seconds = {60, 5, 90, 8};
        System.arraycopy(answers, 0, session.answers, 0, 4);
        System.arraycopy(seconds, 0, session.secs, 0, 4);
        return new MockInsights(QUESTIONS, session);
    }

    @Test
    public void aTestOfOneSubjectIsDividedIntoTopics() {
        assertTrue(insights().partsAreTopics());
        assertEquals(2, insights().parts.get("SQL").questions());
    }

    @Test
    public void aPaperOfSeveralSubjectsIsDividedIntoSubjects() {
        List<Question> questions = Arrays.asList(Questions.practice("a", "dbms", "SQL", 0), Questions.practice("b", "net", "OSI", 0));
        assertFalse(new MockInsights(questions, new MockSession("x", 2, 3, MockSession.MODE_APP)).partsAreTopics());
    }

    @Test
    public void countsHurriedAnswers() {
        assertArrayEquals(new int[]{2, 1}, insights().hurriedAnswers(15));
    }

    @Test
    public void findsSlowAndWeakParts() {
        assertEquals("Keys", insights().slowestPart());
        assertEquals(Integer.valueOf(65), insights().secondsByPart().get("SQL"));
        assertEquals(Arrays.asList("Keys", "SQL"), insights().weakestParts(3));
    }

    @Test
    public void countsByFormat() {
        assertArrayEquals(new int[]{2, 4}, insights().byFormat().get(Format.DIRECT));
    }
}
