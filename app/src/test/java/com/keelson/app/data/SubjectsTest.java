package com.keelson.app.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SubjectsTest {

    private static int questions(final String exam) {
        int total = 0;
        for (String code : Subjects.codes(exam)) {
            total += Subjects.examShare(code);
        }
        return total;
    }

    @Test
    public void eachExamHasTwoHundredQuestions() {
        assertEquals(200, questions(Subjects.PROGRAMMER));
        assertEquals(200, questions(Subjects.ACP));
    }

    @Test
    public void onlyPaperTwoDiffers() {
        assertFalse(Subjects.codes(Subjects.PROGRAMMER).contains("spm"));
        assertFalse(Subjects.codes(Subjects.ACP).contains("prog"));
        assertTrue(Subjects.codes(Subjects.BOTH).contains("prog"));
        assertTrue(Subjects.codes(Subjects.BOTH).contains("spm"));
    }
}
