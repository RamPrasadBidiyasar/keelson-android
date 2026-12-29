package com.keelson.app.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.StringReader;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class BankParserTest {

    private static final String LINE = "past-x_4\tpast\tx.DB\t4\tdbms\tSQL\tworked\t3\tTable:\\n```\\na\u001db\\n```\\nWhich?"
            + "\tone\u001ftwo\u001fthree\u001ffour\t0\u001f2\tACP 2024, Paper I, Q4\tBecause\tA note";

    @Test
    public void readsEveryField() throws Exception {
        Question question = BankParser.parseQuestions(new StringReader(LINE)).get(0);
        assertEquals("past-x_4", question.id);
        assertEquals("x.DB", question.paper);
        assertEquals(4, question.number);
        assertEquals(Format.WORKED, question.format);
        assertEquals(3, question.level);
        assertEquals("Table:\n```\na\tb\n```\nWhich?", question.text);
        assertEquals(Arrays.asList("one", "two", "three", "four"), question.options);
        assertEquals(Arrays.asList(0, 2), question.rightOptions);
        assertEquals("ACP 2024, Paper I, Q4", question.back);
        assertEquals("A note", question.note);
        assertTrue(question.isPast());
    }

    @Test
    public void acceptsEachRightOptionAndNamesThem() throws Exception {
        Question question = BankParser.parseQuestions(new StringReader(LINE)).get(0);
        assertTrue(question.accepts(0));
        assertFalse(question.accepts(1));
        assertTrue(question.accepts(2));
        assertEquals("A or C", question.rightLetters());
    }

    @Test
    public void withoutARightOptionEveryChoiceCounts() {
        Question question = Questions.past("x.DB", 1, "SQL", "");
        assertTrue(question.accepts(3));
        assertEquals("none", question.rightLetters());
    }

    @Test
    public void skipsLinesWithMissingFields() throws Exception {
        List<Question> questions = BankParser.parseQuestions(new StringReader("broken\tline\n\n" + LINE + "\n"));
        assertEquals(1, questions.size());
    }

    @Test
    public void papersCollectTheirQuestionsAndEmptyOnesAreLeftOut() throws Exception {
        List<Question> questions = Arrays.asList(Questions.past("x.DB", 1, "SQL", "0"), Questions.past("x.DB", 5, "SQL", "1"),
                Questions.practice("p1", "dbms", "SQL", 0));
        List<Paper> papers = BankParser.parsePapers(new StringReader("x.DB\tACP 2024\tacp\t3\t0\t\nnone.DB\tOther\tacp\t3\t0\t\n"), questions);
        assertEquals(1, papers.size());
        assertEquals(2, papers.get(0).questions.size());
        assertTrue(papers.get(0).isFor(Subjects.BOTH));
        assertTrue(papers.get(0).isFor(Subjects.ACP));
        assertFalse(papers.get(0).isFor(Subjects.PROGRAMMER));
        assertFalse(papers.get(0).isWhole());
    }

    @Test
    public void anAttemptIsScoredAgainstTheQuestionsItAnswered() throws Exception {
        List<Question> questions = Arrays.asList(Questions.mock("m-new", "mock", "mock_p1_01", 1),
                Questions.mock("m-b", "mock", "mock_p1_01", 2), Questions.mock("m-old", "retired", "mock_p1_01", 1),
                Questions.mock("m-mid", "retired", "mock_p1_01", 1), Questions.practice("p1", "dbms", "SQL", 0));
        List<Paper> papers = BankParser.parsePapers(new StringReader("mock_p1_01\tMock 1, Paper I\tboth\t120\t10\t\n"), questions);
        Bank bank = new Bank(questions, papers);
        assertEquals(Arrays.asList(questions.get(0), questions.get(1)), papers.get(0).questions);
        assertEquals(Arrays.asList(questions.get(4)), bank.all());
        assertEquals(questions.get(2), bank.byId("m-old"));
        assertEquals(Arrays.asList(questions.get(2), questions.get(1)), bank.asTaken("mock_p1_01", new String[0]));
        assertEquals(Arrays.asList(questions.get(3), questions.get(1)), bank.asTaken("mock_p1_01", new String[] {"m-mid", "m-b"}));
        assertEquals(Arrays.asList(questions.get(0), questions.get(1)), bank.asTaken("mock_p1_01", new String[] {"m-gone", "m-b"}));
        assertTrue(bank.asTaken("unknown", new String[0]).isEmpty());
    }

    @Test
    public void aFullPaperTakesItsListedQuestionsInListOrder() throws Exception {
        List<Question> questions = Arrays.asList(Questions.past("x.DB", 1, "SQL", "0"), Questions.past("x.NW", 2, "SQL", "1"),
                Questions.past("x.DB", 3, "SQL", "1"));
        List<Paper> papers = BankParser.parsePapers(new StringReader(
                "x\tACP 2024, Paper I (full paper)\tacp\t120\t10\tpast-x.DB_1\u001fpast-x.NW_2\u001fpast-gone_9\u001fpast-x.DB_3\n"), questions);
        assertEquals(1, papers.size());
        Paper paper = papers.get(0);
        assertEquals(Arrays.asList(questions.get(0), questions.get(1), questions.get(2)), paper.questions);
        assertTrue(paper.isWhole());
        assertEquals(10, paper.extraMinutes);
        assertFalse(paper.isMock());
        assertEquals(0, paper.mockNumber());
    }
}
