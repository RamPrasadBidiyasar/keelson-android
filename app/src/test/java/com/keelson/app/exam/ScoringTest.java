package com.keelson.app.exam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.keelson.app.data.Question;
import com.keelson.app.data.Questions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

/**
 * The marking rules printed on the 2024 papers.
 */
public class ScoringTest {

    private static final double EXACT = 1e-9;

    /** A paper whose right option is always the first. */
    private static List<Question> paper(final int size) {
        List<Question> questions = new ArrayList<>();
        for (int index = 0; index < size; index++) {
            questions.add(Questions.practice("q" + index, "dbms", index < size / 2 ? "SQL" : "Keys", 0));
        }
        return questions;
    }

    private static int[] answers(final int right, final int wrong, final int notAttempted, final int blank) {
        int[] answers = new int[right + wrong + notAttempted + blank];
        Arrays.fill(answers, right, right + wrong, 2);
        Arrays.fill(answers, right + wrong, right + wrong + notAttempted, Scoring.NOT_ATTEMPTED);
        Arrays.fill(answers, right + wrong + notAttempted, answers.length, Scoring.BLANK);
        return answers;
    }

    @Test
    public void aRightAnswerGivesOneMark() {
        assertEquals(100, Scoring.score(paper(100), answers(100, 0, 0, 0)).marks(), EXACT);
    }

    @Test
    public void aWrongAnswerAndAMissingCircleEachCostAThird() {
        assertEquals(60 - 30 / 3.0, Scoring.score(paper(100), answers(60, 30, 10, 0)).marks(), EXACT);
        assertEquals(60 - 30 / 3.0 - 10 / 3.0, Scoring.score(paper(100), answers(60, 30, 0, 10)).marks(), EXACT);
    }

    @Test
    public void theFifthCircleCostsNothing() {
        Scoring.Result result = Scoring.score(paper(100), answers(0, 0, 100, 0));
        assertEquals(0, result.marks(), EXACT);
        assertEquals(100, result.notAttempted);
        assertFalse(result.isDisqualified());
    }

    @Test
    public void moreThanTenPercentWithoutACircleDisqualifies() {
        assertFalse(Scoring.score(paper(100), answers(90, 0, 0, 10)).isDisqualified());
        assertTrue(Scoring.score(paper(100), answers(89, 0, 0, 11)).isDisqualified());
    }

    @Test
    public void anyOfSeveralRightOptionsCounts() {
        List<Question> questions = Arrays.asList(Questions.past("x", 1, "SQL", "0\u001f2"), Questions.past("x", 2, "SQL", "0\u001f2"));
        assertEquals(1 - 1 / 3.0, Scoring.score(questions, new int[]{2, 1}).marks(), EXACT);
    }

    @Test
    public void talliesPartsOfThePaper() {
        Scoring.Result result = Scoring.score(paper(10), answers(5, 5, 0, 0));
        assertEquals(5, result.perTopic.get("SQL").right);
        assertEquals(5, result.perTopic.get("Keys").wrong);
        assertEquals(10, result.perSubject.get("dbms").questions());
        assertEquals(100, result.perTopic.get("SQL").percent(), EXACT);
    }

    @Test
    public void marksAreShownWithTwoDecimalsOnlyWhenNeeded() {
        assertEquals("23", Scoring.marksText(23));
        assertEquals("18.67", Scoring.marksText(56 / 3d));
        assertEquals("-0.33", Scoring.marksText(-1 / 3d));
    }
}
