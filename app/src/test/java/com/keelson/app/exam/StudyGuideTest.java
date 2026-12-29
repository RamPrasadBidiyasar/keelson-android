package com.keelson.app.exam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.keelson.app.data.Bank;
import com.keelson.app.data.NotesIndex;
import com.keelson.app.data.Question;
import com.keelson.app.data.Questions;
import com.keelson.app.store.Progress;
import java.io.StringReader;
import java.util.Arrays;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

public class StudyGuideTest {

    private final Progress progress = new Progress();
    private Bank bank;
    private NotesIndex notes;

    @Before
    public void setUp() throws Exception {
        bank = Questions.bank(Arrays.asList(
                Questions.practice("k1", "dbms", "Keys", 0), Questions.practice("k2", "dbms", "Keys", 0),
                Questions.practice("s1", "dbms", "SQL", 0), Questions.practice("n1", "net", "OSI", 0)));
        notes = NotesIndex.parse(new StringReader("dbms\tdbms/01\t1\tKeys\tnotes\tKeys\tAll keys\ndbms\tdbms/02\t2\tSQL\tnotes\tSQL\tQueries\n"));
    }

    private List<StudyGuide.Step> next() {
        return StudyGuide.next(bank, progress, notes, 3);
    }

    private void answer(final String... ids) {
        for (String id : ids) {
            progress.record(bank.byId(id), 0, 0, 0);
        }
    }

    private void open(final String key, final int percentRead) {
        progress.noteRead.put(key, percentRead);
        progress.lastNote = key;
    }

    @Test
    public void startsWithTheFirstUnreadChapter() {
        StudyGuide.Step step = next().get(0);
        assertEquals("dbms/01", step.chapter.key);
        assertTrue(step.isReading());
        assertFalse(step.isCurrent);
        assertEquals(2, step.questions);
    }

    @Test
    public void goesOnWithTheUnfinishedChapterEvenAfterOtherPractice() {
        open("dbms/02", 40);
        answer("n1");
        progress.lastSubject = "net";
        StudyGuide.Step step = next().get(0);
        assertEquals("dbms/02", step.chapter.key);
        assertTrue(step.isReading());
        assertTrue(step.isCurrent);
        assertEquals(40, step.percentRead);
    }

    @Test
    public void aReadChapterIsPractisedThenTheNextOneFollows() {
        open("dbms/01", 90);
        answer("k1");
        StudyGuide.Step practice = next().get(0);
        assertEquals("dbms/01", practice.chapter.key);
        assertEquals(Arrays.asList("Keys"), practice.topics);
        assertEquals(1, practice.answered);
        assertEquals(2, practice.questions);
        answer("k2");
        StudyGuide.Step following = next().get(0);
        assertEquals("dbms/02", following.chapter.key);
        assertTrue(following.isReading());
    }

    @Test
    public void afterTheLastChapterItGoesBackToTheOnesLeftOut() {
        open("dbms/02", 100);
        answer("s1");
        assertEquals("dbms/01", next().get(0).chapter.key);
    }

    @Test
    public void aFinishedSubjectGivesWayToTheNextOne() {
        progress.noteRead.put("dbms/01", 100);
        open("dbms/02", 100);
        answer("k1", "k2", "s1");
        StudyGuide.Step step = next().get(0);
        assertEquals("net", step.subject);
        assertFalse(step.isCurrent);
        assertNull(step.chapter);
        assertEquals(Arrays.asList("OSI"), step.topics);
    }

    @Test
    public void aTopicOfTwoChaptersIsPractisedAfterTheSecond() throws Exception {
        notes = NotesIndex.parse(new StringReader("dbms\tdbms/01\t1\tKeys 1\tnotes\tKeys\tA\ndbms\tdbms/02\t2\tKeys 2\tnotes\tKeys\tB\n"));
        open("dbms/01", 100);
        assertEquals("dbms/02", next().get(0).chapter.key);
        open("dbms/02", 100);
        assertFalse(next().get(0).isReading());
        assertEquals(2, next().get(0).questions);
    }

    @Test
    public void aChapterOfAnotherExamIsNotContinued() {
        open("dbms/01", 40);
        progress.exam = "acp";
        assertTrue(next().get(0).isCurrent);
        progress.lastNote = "prog/01";
        assertFalse(next().get(0).isCurrent);
    }

    @Test
    public void thePracticeOpenedLastIsOfferedUnlessAStepCoversIt() {
        open("dbms/01", 40);
        progress.lastSubject = "dbms";
        progress.lastTopic = "SQL";
        StudyGuide.Resume resume = StudyGuide.resume(bank, progress, next());
        assertEquals("SQL", resume.topic);
        assertEquals(1, resume.left);
        progress.lastSubject = "net";
        progress.lastTopic = "OSI";
        assertNull(StudyGuide.resume(bank, progress, next()));
        progress.lastSubject = "";
        assertNull(StudyGuide.resume(bank, progress, next()));
    }

    @Test
    public void suggestsNothingWhenAllIsDone() {
        progress.noteRead.put("dbms/01", 100);
        progress.noteRead.put("dbms/02", 100);
        for (Question question : bank.all()) {
            progress.record(question, 0, 0, 0);
        }
        assertTrue(next().isEmpty());
    }

    @Test
    public void onlySubjectsOfTheChosenExamAreShown() {
        Bank both = Questions.bank(Arrays.asList(Questions.practice("j", "prog", "Java", 0), Questions.practice("r", "spm", "Risk", 0)));
        progress.exam = "acp";
        List<StudyGuide.SubjectState> subjects = StudyGuide.subjects(both, progress, notes);
        assertEquals(1, subjects.size());
        assertEquals("spm", subjects.get(0).code);
    }
}
