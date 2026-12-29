package com.keelson.app.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.Reader;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;

/**
 * Checks the question bank, tests and notes that are shipped in the app.
 */
public class ShippedContentTest {

    @Test
    public void everyLineOfTheBankIsRead() throws Exception {
        long lines = Files.lines(new File("src/main/assets/bank.tsv").toPath()).count();
        Bank bank = Questions.shipped();
        int mockQuestions = 0;
        for (Paper paper : bank.papers(Subjects.BOTH)) {
            mockQuestions += paper.isMock() ? paper.questions.size() : 0;
        }
        long retired = Files.lines(new File("src/main/assets/bank.tsv").toPath()).filter(line -> "retired".equals(line.split("\t", 3)[1])).count();
        assertEquals(lines, bank.all().size() + bank.cards().size() + mockQuestions + retired);
        assertEquals(11082, bank.all().size());
        assertEquals(4500, mockQuestions);
    }

    @Test
    public void everyQuestionCanBeShownAndAnswered() throws Exception {
        for (Question question : Questions.shipped().all()) {
            assertEquals(question.id, 4, new HashSet<>(question.options).size());
            assertFalse(question.id, question.explanation.isEmpty());
            assertTrue(question.id, question.level >= 1 && question.level <= 3);
            assertTrue(question.id, question.isPast() || question.rightOptions.size() == 1);
            assertTrue(question.id, !question.isPast() || !question.back.isEmpty());
            assertEquals(question.id + " has an open code block", 0, (question.text.split("```", -1).length - 1) % 2);
        }
    }

    @Test
    public void testsHaveTheirQuestionsInOrderAndEnoughTime() throws Exception {
        Bank bank = Questions.shipped();
        assertEquals(45 + 12 + 29, bank.papers(Subjects.BOTH).size());
        assertEquals(30 + 6 + 15, bank.papers(Subjects.PROGRAMMER).size());
        assertEquals(30 + 6 + 14, bank.papers(Subjects.ACP).size());
        for (Paper paper : bank.papers(Subjects.BOTH)) {
            if (paper.isWhole()) {
                assertEquals(paper.id, 120, paper.minutes);
                assertEquals(paper.id, 10, paper.extraMinutes);
            } else {
                assertTrue(paper.id, paper.minutes * 60 >= paper.questions.size() * 72);
            }
            int before = 0;
            for (Question question : paper.questions) {
                assertTrue(question.id, question.number > before);
                assertFalse(question.id, question.rightOptions.isEmpty());
                before = question.number;
            }
        }
    }

    @Test
    public void everyMockHasBothPapersOfHundredUnseenQuestions() throws Exception {
        Bank bank = Questions.shipped();
        Set<String> practised = new HashSet<>();
        for (Question question : bank.all()) {
            practised.add(question.id);
        }
        Set<String> inMocks = new HashSet<>();
        int mocks = 0;
        for (Paper paper : bank.papers(Subjects.BOTH)) {
            if (!paper.isMock()) {
                continue;
            }
            mocks++;
            assertEquals(paper.id, 100, paper.questions.size());
            for (Question question : paper.questions) {
                assertTrue(question.id, question.isMock() && inMocks.add(question.id) && !practised.contains(question.id));
                assertEquals(question.id, 4, new HashSet<>(question.options).size());
                assertEquals(question.id, 1, question.rightOptions.size());
                assertFalse(question.id, question.explanation.isEmpty());
                assertEquals(question.id + " has an open code block", 0, (question.text.split("```", -1).length - 1) % 2);
            }
            for (String exam : new String[]{Subjects.PROGRAMMER, Subjects.ACP}) {
                Paper partner = bank.mockPartner(paper, exam);
                if (paper.isFor(exam)) {
                    assertNotNull(paper.id + " " + exam, partner);
                    assertEquals(paper.mockNumber(), partner.mockNumber());
                    assertEquals(paper, bank.mockPartner(partner, exam));
                }
            }
        }
        assertEquals(45, mocks);
    }

    @Test
    public void everyTopicHasAChapterAndEveryChapterItsFiles() throws Exception {
        Bank bank = Questions.shipped();
        NotesIndex notes;
        try (Reader reader = Questions.asset("notes/index.tsv")) {
            notes = NotesIndex.parse(reader);
        }
        assertEquals(new HashSet<>(bank.subjects(Subjects.BOTH)), new HashSet<>(notes.subjects()));
        Pattern image = Pattern.compile("<img src=\"([^\"]+)\"");
        Set<String> shown = new HashSet<>();
        for (String subject : notes.subjects()) {
            for (String topic : bank.topics(subject)) {
                assertNotNull(topic, notes.chapterFor(subject, topic));
            }
            for (NotesIndex.Chapter chapter : notes.chapters(subject)) {
                for (String topic : chapter.topics) {
                    assertFalse(topic, bank.byTopic(subject, topic).isEmpty());
                }
                String html = new String(Files.readAllBytes(new File("src/main/assets/" + chapter.asset()).toPath()), "UTF-8");
                Matcher matcher = image.matcher(html);
                while (matcher.find()) {
                    assertTrue(matcher.group(1), new File("src/main/assets/notes/" + subject + "/" + matcher.group(1)).isFile());
                    shown.add(subject + "/" + matcher.group(1));
                }
            }
        }
        assertEquals(185, shown.size());
    }
}
