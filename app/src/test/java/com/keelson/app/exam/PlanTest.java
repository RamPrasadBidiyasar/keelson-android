package com.keelson.app.exam;

import static org.junit.Assert.assertEquals;

import com.keelson.app.data.Questions;
import com.keelson.app.store.Progress;
import java.time.LocalDate;
import java.util.Collections;
import org.junit.Test;

public class PlanTest {

    private static final Plan PLAN = new Plan(LocalDate.of(2028, 6, 30));

    @Test
    public void phasesAreCountedBackFromTheExam() {
        assertEquals(LocalDate.of(2028, 5, 31), PLAN.phaseStart(3));
        assertEquals(LocalDate.of(2028, 1, 22), PLAN.phaseStart(2));
        assertEquals(1, PLAN.phase(LocalDate.of(2026, 12, 28)));
        assertEquals(2, PLAN.phase(LocalDate.of(2028, 1, 22)));
        assertEquals(3, PLAN.phase(LocalDate.of(2028, 6, 1)));
        assertEquals("1 · Subjects\nuntil 21 Jan 2028", PLAN.phaseLabel(1));
        assertEquals("2 · Mocks + weak\n22 Jan – 30 May", PLAN.phaseLabel(2));
    }

    @Test
    public void mocksAreSpreadOverTheirPhase() {
        assertEquals(LocalDate.of(2028, 1, 22), PLAN.mockDate(1));
        assertEquals(LocalDate.of(2028, 1, 30), PLAN.mockDate(2));
        assertEquals(LocalDate.of(2028, 5, 22), PLAN.mockDate(Plan.MOCKS));
        assertEquals(2, PLAN.phase(PLAN.mockDate(Plan.MOCKS)));
    }

    @Test
    public void daysLeftNeverGoBelowZero() {
        assertEquals(550, PLAN.daysLeft(LocalDate.of(2026, 12, 28)));
        assertEquals(0, PLAN.daysLeft(LocalDate.of(2028, 7, 5)));
    }

    @Test
    public void theAutomaticGoalFinishesTheBankButIsNeverTiny() {
        LocalDate today = LocalDate.of(2026, 12, 28);
        assertEquals(30, PLAN.autoGoal(2044, today));
        assertEquals(30, PLAN.autoGoal(15_600, today));
        assertEquals(40, PLAN.autoGoal(15_601, today));
        assertEquals(Plan.GOAL_MAX, PLAN.autoGoal(9000, LocalDate.of(2028, 6, 20)));
    }

    @Test
    public void aGoalSetByHandStays() {
        Progress progress = new Progress();
        progress.goalCustom = true;
        progress.goal = 70;
        Plan.syncAutoGoal(progress, Collections.nCopies(5000, Questions.practice("p", "dbms", "SQL", 0)));
        assertEquals(70, progress.goal);
    }
}
