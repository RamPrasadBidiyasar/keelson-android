package com.keelson.app.exam;

import com.keelson.app.data.Question;
import com.keelson.app.store.Progress;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * The preparation plan, counted back from the exam date: three phases and the automatic daily goal.
 *
 * <p>The exam date can be changed in Settings, so an instance holds one date and is cheap to make again.
 */
public final class Plan {
    /** No date has been announced; the learner aims for the middle of 2028 and can change the date in Settings. */
    public static final LocalDate EXPECTED_EXAM = LocalDate.of(2028, 6, 30);
    public static final int GOAL_MIN = 10, GOAL_MAX = 300, GOAL_DEFAULT = 30;

    /** Lengths in days of the phases: subject practice, mocks with weak topics, revision. */
    public static final int[] PHASE_DAYS = {390, 130, 30};
    /** Mocks of each exam, spread over the phase of mocks and weak topics. */
    public static final int MOCKS = 15;
    private static final String[] PHASE_NAMES = {"1 · Subjects", "2 · Mocks + weak", "3 · Revision"};
    /** The automatic goal never asks for fewer; more subjects are still being added to the bank. */
    private static final int AUTO_GOAL_MIN = 30;

    private static final String[] MONTHS_SHORT = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};

    public final LocalDate exam;

    public Plan(final LocalDate exam) {
        this.exam = exam;
    }

    /**
     * Returns the days left before the exam.
     *
     * @param today Current date
     * @return Whole days, 0 on the exam day and after it
     */
    public int daysLeft(final LocalDate today) {
        return (int) Math.max(0, ChronoUnit.DAYS.between(today, exam));
    }

    /**
     * Returns the first day of a phase.
     *
     * @param phase Phase 1 to 3, or 4 for the day after the last phase, which is the exam day
     * @return The date
     */
    public LocalDate phaseStart(final int phase) {
        int days = 0;
        for (int index = phase - 1; index < PHASE_DAYS.length; index++) {
            days += PHASE_DAYS[index];
        }
        return exam.minusDays(days);
    }

    /**
     * Returns the phase of a day.
     *
     * @param today Current date
     * @return 1 (also before the plan starts), 2 or 3 (also after the exam)
     */
    public int phase(final LocalDate today) {
        if (today.isBefore(phaseStart(2))) {
            return 1;
        }
        return today.isBefore(phaseStart(3)) ? 2 : 3;
    }

    /**
     * Returns how much of the current phase has passed, counting today as started.
     *
     * @param today Current date
     * @return 0 to 1
     */
    public float phaseFraction(final LocalDate today) {
        int phase = phase(today);
        long passed = ChronoUnit.DAYS.between(phaseStart(phase), today) + 1;
        return Math.max(0f, Math.min(1f, passed / (float) PHASE_DAYS[phase - 1]));
    }

    /**
     * Returns the two-line label of a phase, for example "2 · Mocks + weak" over "23 Jan – 30 May". The first phase
     * has already begun for the learner, whatever its counted start, so it only shows its last day.
     *
     * @param phase Phase 1 to 3
     * @return Name and dates, separated by a line break
     */
    public String phaseLabel(final int phase) {
        String lastDay = dayAndMonth(phaseStart(phase + 1).minusDays(1));
        String dates = phase == 1 ? "until " + lastDay + " " + phaseStart(2).minusDays(1).getYear() : dayAndMonth(phaseStart(phase)) + " – " + lastDay;
        return PHASE_NAMES[phase - 1] + "\n" + dates;
    }

    /**
     * Returns the day planned for a mock. The mocks are spread evenly over the phase of mocks and weak topics, the first
     * on its first day; both papers of a mock belong to the same day, as in the exam.
     *
     * @param number Mock 1 to {@link #MOCKS}
     * @return The date
     */
    public LocalDate mockDate(final int number) {
        return phaseStart(2).plusDays((long) (number - 1) * PHASE_DAYS[1] / MOCKS);
    }

    /**
     * Returns the questions a day needed to finish the bank before the revision phase.
     *
     * @param questions Questions in the bank not answered yet
     * @param today     Current date
     * @return Goal rounded up to 10, at least {@link #AUTO_GOAL_MIN} and at most {@link #GOAL_MAX}
     */
    public int autoGoal(final int questions, final LocalDate today) {
        int activeDays = Math.max(1, daysLeft(today) - PHASE_DAYS[2]);
        return clampGoal(Math.max(AUTO_GOAL_MIN, (int) Math.ceil(questions / (double) activeDays / 10) * 10));
    }

    /**
     * Sets the learner's daily goal to the automatic one, unless a goal was chosen in Settings.
     *
     * @param progress  Learner's progress; its goal is changed
     * @param questions Questions in the bank; answers to other questions, such as those of mocks, do not count
     */
    public static void syncAutoGoal(final Progress progress, final List<Question> questions) {
        if (!progress.goalCustom && !questions.isEmpty()) {
            int left = questions.size() - Stats.solved(questions, progress);
            progress.goal = progress.plan().autoGoal(left, LocalDate.now(progress.zone));
        }
    }

    public static int clampGoal(final int goal) {
        return Math.max(GOAL_MIN, Math.min(GOAL_MAX, goal));
    }

    private static String dayAndMonth(final LocalDate date) {
        return date.getDayOfMonth() + " " + MONTHS_SHORT[date.getMonthValue() - 1];
    }
}
