package com.keelson.app.exam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.keelson.app.data.Bank;
import com.keelson.app.data.Paper;
import com.keelson.app.data.Questions;
import com.keelson.app.store.Progress;
import com.keelson.app.store.ProgressCodec;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.Test;

public class ReportTest {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final long NOW = LocalDate.of(2027, 3, 4).atTime(18, 0).atZone(INDIA).toInstant().toEpochMilli();

    @Test
    public void describesATestAndCarriesTheRawProgress() throws Exception {
        Bank bank = Questions.shipped();
        Progress progress = new Progress();
        progress.zone = INDIA;
        Paper paper = bank.paper("prog_2024_p1.DB");
        MockSession session = new MockSession(paper.id, paper.questions.size(), paper.minutes, MockSession.MODE_APP);
        session.answers[0] = paper.questions.get(0).rightOptions.get(0);
        session.submitted = true;
        session.submittedAt = NOW;
        progress.mocks.put(paper.id, session);
        progress.recordMock(paper.questions, session, NOW);

        String report = Report.build(bank, progress, null, NOW);
        assertTrue(report.contains("Programmer 2024, Paper I: DBMS, submitted 2027-03-04 18:00"));
        assertTrue(report.contains("marks -8.33 / 29 · right 1 · wrong 0 · not attempted 0 · blank 28"));
        String raw = report.substring(report.indexOf(Report.RAW_MARK) + Report.RAW_MARK.length() + 1);
        assertEquals(1, ProgressCodec.decode(raw).attempts.size());
        assertEquals("Keelson-report-2027-03-04.txt", Report.fileName(progress, NOW));
    }
}
