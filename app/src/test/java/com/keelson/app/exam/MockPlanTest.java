package com.keelson.app.exam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.keelson.app.data.Bank;
import com.keelson.app.data.Paper;
import com.keelson.app.data.Questions;
import com.keelson.app.data.Subjects;
import com.keelson.app.store.Progress;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/** The exam is on 30 June 2028: mocks from 22 January to 22 May, revision from 31 May. */
public class MockPlanTest {

    private static final LocalDate EARLY = LocalDate.of(2026, 12, 29);
    private static Bank bank;

    private final Progress progress = new Progress();

    @BeforeClass
    public static void readBank() throws Exception {
        bank = Questions.shipped();
    }

    @Before
    public void setUp() {
        progress.zone = ZoneOffset.UTC;
        progress.exam = Subjects.PROGRAMMER;
    }

    private MockPlan plan(final LocalDate today) {
        return new MockPlan(bank, progress, today);
    }

    private void submit(final String paperId, final LocalDate day) {
        MockSession session = new MockSession(paperId, 100, 120, MockSession.MODE_APP);
        session.submitted = true;
        session.submittedAt = day.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli();
        progress.mocks.put(paperId, session);
    }

    private void take(final int number, final LocalDate day) {
        for (Paper paper : plan(EARLY).papersByMock().get(number)) {
            submit(paper.id, day);
        }
    }

    @Test
    public void nothingTakenKeepsTheUsualDates() {
        MockPlan plan = plan(EARLY);
        assertEquals(1, plan.nextNumber());
        assertEquals(LocalDate.of(2028, 1, 22), plan.date(1));
        assertEquals(LocalDate.of(2028, 1, 30), plan.date(2));
        assertEquals(LocalDate.of(2028, 5, 22), plan.date(15));
        assertNull(plan.missedDate());
    }

    @Test
    public void onScheduleEveryMockKeepsItsUsualDate() {
        for (int taken = 0; taken < Plan.MOCKS; taken++) {
            LocalDate today = taken == 0 ? EARLY : progress.plan().mockDate(taken);
            if (taken > 0) {
                take(taken, today);
            }
            MockPlan plan = plan(today);
            for (int number = taken + 1; number <= Plan.MOCKS; number++) {
                assertEquals(progress.plan().mockDate(number), plan.date(number));
            }
        }
    }

    @Test
    public void aMissedMockIsDueTodayAndTheOthersCloseUp() {
        LocalDate today = LocalDate.of(2028, 2, 21);
        MockPlan plan = plan(today);
        assertEquals(today, plan.date(1));
        assertEquals(LocalDate.of(2028, 1, 22), plan.missedDate());
        assertEquals(LocalDate.of(2028, 2, 27), plan.date(2));
        assertEquals(LocalDate.of(2028, 5, 22), plan.date(15));
    }

    @Test
    public void mocksTakenEarlyGiveTheOthersWiderGaps() {
        for (int number = 1; number <= 5; number++) {
            take(number, LocalDate.of(2027, 10, number));
        }
        MockPlan plan = plan(LocalDate.of(2027, 11, 1));
        assertEquals(6, plan.nextNumber());
        assertNull(plan.date(5));
        assertEquals(LocalDate.of(2028, 1, 22), plan.date(6));
        assertEquals(LocalDate.of(2028, 2, 4), plan.date(7));
        assertEquals(LocalDate.of(2028, 5, 22), plan.date(15));
    }

    @Test
    public void theNextMockKeepsItsDateUntilThatDayHasPassed() {
        take(1, LocalDate.of(2028, 1, 22));
        LocalDate due = plan(LocalDate.of(2028, 1, 23)).date(2);
        assertEquals(LocalDate.of(2028, 1, 30), due);
        MockPlan onTheDay = plan(due);
        assertEquals(due, onTheDay.date(2));
        assertNull(onTheDay.missedDate());
        assertEquals(due, plan(due.plusDays(1)).missedDate());
    }

    @Test
    public void aMockCountsOnlyWithAllPapersOfTheExam() {
        submit("mock_p1_01", LocalDate.of(2028, 1, 22));
        assertEquals(1, plan(LocalDate.of(2028, 1, 22)).nextNumber());
        submit("mock_prog_p2_01", LocalDate.of(2028, 1, 23));
        assertEquals(2, plan(LocalDate.of(2028, 1, 23)).nextNumber());
        progress.exam = Subjects.BOTH;
        assertEquals(1, plan(LocalDate.of(2028, 1, 23)).nextNumber());
    }

    @Test
    public void pastPapersDoNotMoveTheDates() {
        submit("prog_2024_p1", LocalDate.of(2028, 1, 10));
        assertEquals(LocalDate.of(2028, 1, 22), plan(LocalDate.of(2028, 1, 11)).date(1));
    }

    @Test
    public void lateMocksRunIntoRevisionOneADayAndStopAWeekBeforeTheExam() {
        MockPlan plan = plan(LocalDate.of(2028, 6, 15));
        assertEquals(LocalDate.of(2028, 6, 15), plan.date(1));
        assertEquals(LocalDate.of(2028, 6, 16), plan.date(2));
        assertEquals(LocalDate.of(2028, 6, 23), plan.date(9));
        assertNull(plan.date(10));
        assertNull(plan(LocalDate.of(2028, 7, 5)).date(1));
    }

    @Test
    public void theLastMockAndNoMockLeft() {
        for (int number = 1; number <= 14; number++) {
            take(number, LocalDate.of(2028, 5, number));
        }
        MockPlan plan = plan(LocalDate.of(2028, 5, 15));
        assertEquals(15, plan.nextNumber());
        assertEquals(LocalDate.of(2028, 5, 22), plan.date(15));
        take(15, LocalDate.of(2028, 5, 22));
        assertEquals(0, plan(LocalDate.of(2028, 5, 23)).nextNumber());
    }

    @Test
    public void twoMocksNeverShareADay() {
        for (LocalDate today = LocalDate.of(2028, 1, 1); today.isBefore(LocalDate.of(2028, 6, 30)); today = today.plusDays(1)) {
            MockPlan plan = plan(today);
            for (int number = 2; number <= Plan.MOCKS && plan.date(number) != null; number++) {
                assertTrue(plan.date(number).isAfter(plan.date(number - 1)));
                assertFalse(plan.date(number).isBefore(today));
            }
        }
    }
}
