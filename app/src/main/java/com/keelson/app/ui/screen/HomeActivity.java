package com.keelson.app.ui.screen;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.keelson.app.R;
import com.keelson.app.data.Bank;
import com.keelson.app.data.BankStore;
import com.keelson.app.data.NotesIndex;
import com.keelson.app.data.Paper;
import com.keelson.app.data.Subjects;
import com.keelson.app.exam.MockPlan;
import com.keelson.app.exam.MockSession;
import com.keelson.app.exam.Plan;
import com.keelson.app.exam.PracticeSet;
import com.keelson.app.exam.RevisionDeck;
import com.keelson.app.exam.Stats;
import com.keelson.app.exam.StudyGuide;
import com.keelson.app.exam.Weakest;
import com.keelson.app.store.Progress;
import com.keelson.app.ui.Anim;
import com.keelson.app.ui.BaseActivity;
import com.keelson.app.ui.Nav;
import com.keelson.app.ui.TabBar;
import com.keelson.app.ui.UI;
import com.keelson.app.ui.widget.BarView;
import com.keelson.app.ui.widget.RingView;
import java.time.LocalDate;
import java.util.List;

/**
 * Home, "Today" (board 1): countdown and phases, then today's goal ring, what to study next and today's plan, in
 * that order.
 */
public class HomeActivity extends BaseActivity {
    private LinearLayout body;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        body = UI.col(this);
        UI.pad(body, 20, 14, 20, 16);
        setScreen(body, TabBar.HOME, true);
        com.keelson.app.alarm.Reminder.ensureChannel(this);
        // First open : let the learner pick a colour once.
        if (state == null && !progress().themeAsked) startActivity(new android.content.Intent(this, ThemePickActivity.class));
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        body.removeAllViews();
        Progress p = progress();
        Bank bank = BankStore.get(this);
        Plan.syncAutoGoal(p, bank.all());
        long now = System.currentTimeMillis();
        LocalDate today = LocalDate.ofEpochDay(p.epochDay(now));
        int goal = Plan.clampGoal(p.goal);
        Progress.Day day = p.today(now);
        int streak = p.streak(today.toEpochDay());

        // Header: date, greeting, streak
        LinearLayout head = UI.row(this);
        LinearLayout hl = UI.col(this);
        hl.addView(UI.text(this, UI.weekdayDate(today), 13, UI.MUTED, UI.SEMI));
        hl.addView(UI.lines(UI.text(this, "Ready when you are", 26, UI.INK, UI.BOLD), 1.05f));
        head.addView(hl, UI.lpW(1));
        TextView badge = UI.text(this, String.valueOf(streak), 16, UI.SAFFRON_INK, UI.BOLD);
        android.graphics.drawable.Drawable flame = getDrawable(R.drawable.ic_flame).mutate();
        flame.setTint(UI.SAFFRON);
        flame.setBounds(0, 0, UI.dp(this, 18), UI.dp(this, 18));
        badge.setCompoundDrawables(flame, null, null, null);
        badge.setCompoundDrawablePadding(UI.dp(this, 4));
        badge.setGravity(Gravity.CENTER_VERTICAL);
        badge.setBackground(UI.rr(this, UI.SAFFRON_BG, 999));
        UI.pad(badge, 9, 6, 12, 6);
        badge.setContentDescription("Streak " + streak + " days");
        head.addView(badge);
        UI.add(body, head, 0);

        // Exam card
        Plan examPlan = p.plan();
        LinearLayout exam = UI.col(this);
        exam.setBackground(UI.rr(this, UI.NAVY, 18));
        UI.pad(exam, 18, 14, 18, 12);
        exam.addView(UI.text(this, "Exam · " + UI.fullDate(examPlan.exam) + (p.examDateSet ? "" : " (expected)"), 13, UI.NAVY_SOFT, UI.SEMI));
        int left = examPlan.daysLeft(today);
        String big = left > 0 ? left + " days left" : today.isAfter(examPlan.exam) ? "The exam is over" : "Exam day. Good luck!";
        exam.addView(UI.lines(UI.text(this, big, 22, UI.ON_NAVY, UI.BOLD), 1.1f));
        exam.addView(UI.text(this, "Syllabus covered: " + Weakest.coverage(bank, p) + "% · tests taken: " + p.mocksDone() + " / " + bank.papers(p.exam).size(), 13, UI.NAVY_SOFT, UI.REG));
        exam.addView(phaseStrip(examPlan, today), phaseLp(12));
        exam.addView(phaseLabels(examPlan, today), phaseLp(5));
        exam.setContentDescription(left + " day plan: phase " + examPlan.phase(today) + " is running");
        UI.add(body, exam, 14);

        // Today's plan
        LinearLayout plan = UI.card(this, 18);
        UI.pad(plan, 6, 8, 6, 8);
        TextView ph = UI.text(this, "Today's plan", 13, UI.MUTED, UI.BOLD);
        ph.setLetterSpacing(.02f);
        UI.pad(ph, 14, 6, 14, 2);
        plan.addView(ph);
        int cards = RevisionDeck.today(bank, p, now).size() + RevisionDeck.wrongMcqsDue(bank, p, now);
        if (cards > 0) {
            plan.addView(task(R.drawable.ic_redo, UI.SAFFRON_BG, UI.SAFFRON_ICON, cards + " cards and questions to revise",
                    "Past mistakes and flashcards · ~" + Math.max(1, Math.round(cards * .4f)) + " min", "first", new Runnable() {
                        @Override
                        public void run() {
                            Nav.open(HomeActivity.this, "RevisionActivity");
                        }
                    }));
        } else {
            plan.addView(task(R.drawable.ic_redo, UI.SAFFRON_BG, UI.SAFFRON_ICON, "Nothing to revise today",
                    "Wrong answers come back here the next day", null, null));
        }
        final String[] weak = Weakest.topic(bank, p, 5);
        if (weak != null) {
            plan.addView(task(R.drawable.ic_warn, UI.WRONG_BG, UI.WRONG, "Weak topic: " + weak[1],
                    Subjects.label(weak[0]) + " · " + weak[2] + " right · " + weak[3] + " questions", null, new Runnable() {
                        @Override
                        public void run() {
                            Nav.practice(HomeActivity.this, weak[0], weak[1], PracticeSet.Mode.NEW_FIRST.name(), null, null);
                        }
                    }));
        } else {
            plan.addView(task(R.drawable.ic_warn, UI.WRONG_BG, UI.WRONG, "Weak topic",
                    "Shown here once you have done 5 questions of a topic", null, new Runnable() {
                        @Override
                        public void run() {
                            Nav.open(HomeActivity.this, "SubjectsActivity");
                        }
                    }));
        }
        final Paper next = nextTest(bank, p);
        if (next != null) {
            String time = next.minutes + (next.isWhole() ? " + " + next.extraMinutes : "") + " min";
            plan.addView(task(R.drawable.ic_clock, UI.INDIGO_SOFT, UI.INDIGO, "Test: " + next.title,
                    next.questions.size() + (next.isMock() ? " new questions · " : " real questions · ") + time, next.isMock() ? "due" : null, new Runnable() {
                        @Override
                        public void run() {
                            Intent tests = Nav.intent(HomeActivity.this, "MocksActivity");
                            tests.putExtra(MocksActivity.EXTRA_PAPER, next.id);
                            Nav.open(HomeActivity.this, tests);
                        }
                    }));
        }
        plan.addView(task(R.drawable.ic_bars, UI.CORRECT_BG, UI.CORRECT, "How every subject is going", "What is done, and where you are weak", null, new Runnable() {
            @Override
            public void run() {
                Nav.open(HomeActivity.this, "ProgressActivity");
            }
        }));

        // What to study next
        View guide = nextStep(bank, p);

        // Goal card
        LinearLayout goalCard = UI.card(this, 18);
        UI.pad(goalCard, 18, 16, 18, 16);
        LinearLayout gr = UI.row(this);
        FrameLayout ringBox = new FrameLayout(this);
        RingView ring = new RingView(this, UI.INDIGO_SOFT, UI.INDIGO, 9);
        ringBox.addView(ring, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout mid = UI.col(this);
        mid.setGravity(Gravity.CENTER);
        TextView doneN = UI.text(this, String.valueOf(day.done), 22, UI.INK, UI.BOLD);
        UI.lines(doneN, 1.3f);
        mid.addView(doneN, new LinearLayout.LayoutParams(-2, -2));
        mid.addView(UI.lines(UI.text(this, "/ " + goal, 12, UI.MUTED, UI.REG), 1.3f), new LinearLayout.LayoutParams(-2, -2));
        ringBox.addView(mid, new FrameLayout.LayoutParams(-1, -1));
        gr.addView(ringBox, new LinearLayout.LayoutParams(UI.dp(this, 84), UI.dp(this, 84)));
        ring.setProgress(day.done / (float) goal, true);
        LinearLayout gt = UI.col(this);
        gt.addView(UI.text(this, "Today's goal", 17, UI.INK, UI.BOLD));
        int need = goal - day.done;
        String line = need > 0
                ? need + " more questions bring your streak to " + daysText(p.streakIfTodayMet(today.toEpochDay())) + "."
                : "Goal reached! Your streak is " + daysText(streak) + ".";
        gt.addView(UI.lines(UI.text(this, line, 14, UI.INK2, UI.REG), 1.2f));
        LinearLayout stats = UI.row(this);
        stats.addView(stat("+" + day.xp, " XP"));
        UI.add(stats, stat(Stats.accuracy(day.right, day.answered()), " right"), 12);
        UI.add(stats, stat(String.valueOf(day.minutes()), " min"), 12);
        LinearLayout.LayoutParams sl = UI.matchWrap();
        sl.topMargin = UI.dp(this, 4);
        gt.addView(stats, sl);
        LinearLayout.LayoutParams gl = UI.lpW(1);
        gl.leftMargin = UI.dp(this, 16);
        gr.addView(gt, gl);
        goalCard.addView(gr);

        // shown in the order: goal, what to study next, today's plan
        UI.add(body, goalCard, 14);
        UI.add(body, guide, 14);
        UI.add(body, plan, 14);
        Anim.stagger(80, exam, goalCard, guide, plan);
    }

    private static String daysText(final int days) {
        return days == 1 ? "1 day" : days + " days";
    }

    private TextView stat(String value, String label) {
        android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder();
        b.append(value);
        b.setSpan(new android.text.style.ForegroundColorSpan(UI.INK), 0, value.length(), 0);
        b.setSpan(com.keelson.app.ui.UI.boldSpan(), 0, value.length(), 0);
        b.append(label);
        return UI.text(this, b, 13, UI.INK2, UI.REG);
    }

    private static final int[] PHASE_WEIGHTS = {13, 11, 9};

    private LinearLayout.LayoutParams phaseLp(float top) {
        LinearLayout.LayoutParams lp = UI.matchWrap();
        lp.topMargin = UI.dp(this, top);
        return lp;
    }

    private View phaseStrip(Plan examPlan, LocalDate today) {
        LinearLayout strip = UI.row(this);
        int current = examPlan.phase(today);
        float frac = examPlan.phaseFraction(today);
        for (int k = 1; k <= 3; k++) {
            FrameLayout seg = new FrameLayout(this);
            seg.setBackground(UI.rr(this, UI.NAVY_TRACK, 3));
            seg.setClipToOutline(true);
            float fill = k < current ? 1f : k == current ? frac : 0f;
            if (fill > 0) {
                View f = new View(this);
                f.setBackgroundColor(UI.ON_NAVY);
                seg.addView(f, new FrameLayout.LayoutParams(0, -1));
                final View fv = f;
                final float ff = fill;
                seg.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                    @Override
                    public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                        int w = Math.round((r - l) * ff);
                        if (fv.getLayoutParams().width != w) {
                            fv.getLayoutParams().width = w;
                            fv.post(new Runnable() {
                                @Override
                                public void run() {
                                    fv.requestLayout();
                                }
                            });
                        }
                    }
                });
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, UI.dp(this, 6), PHASE_WEIGHTS[k - 1]);
            if (k > 1) lp.leftMargin = UI.dp(this, 4);
            strip.addView(seg, lp);
        }
        return strip;
    }

    private View phaseLabels(Plan examPlan, LocalDate today) {
        LinearLayout labels = UI.row(this);
        labels.setGravity(Gravity.TOP);
        int current = examPlan.phase(today);
        for (int k = 1; k <= 3; k++) {
            boolean on = k == current;
            TextView t = UI.lines(UI.text(this, examPlan.phaseLabel(k), 11,
                    on ? UI.ON_NAVY : UI.NAVY_SOFT, on ? UI.BOLD : UI.REG), 1.0f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, PHASE_WEIGHTS[k - 1]);
            if (k > 1) lp.leftMargin = UI.dp(this, 4);
            labels.addView(t, lp);
        }
        return labels;
    }

    /**
     * "What to study next": the study guide's first step as the main button (go on with the chapter opened last, its
     * questions or the next chapter), two other subjects as small rows, and the practice opened last unless one of those
     * covers it.
     */
    private View nextStep(final Bank bank, final Progress progress) {
        LinearLayout card = UI.card(this, 18);
        UI.pad(card, 16, 14, 16, 12);
        if (progress.attempts.isEmpty() && progress.revision.isEmpty() && progress.noteRead.isEmpty()) {
            TextView startCue = UI.tag(this, "Start here", UI.INDIGO_SOFT, UI.INDIGO);
            LinearLayout.LayoutParams cueParams = new LinearLayout.LayoutParams(-2, -2);
            cueParams.bottomMargin = UI.dp(this, 8);
            card.addView(startCue, cueParams);
        }
        card.addView(UI.text(this, "What to study next", 17, UI.INK, UI.BOLD));
        List<StudyGuide.Step> steps = StudyGuide.next(bank, progress, NotesIndex.get(this), 3);
        if (steps.isEmpty()) {
            UI.add(card, UI.lines(UI.text(this, "Every question of every subject is done. Now work on tests and revision.", 15, UI.INK2, UI.REG), 1.3f), 10);
            return card;
        }
        UI.add(card, mainStep(steps.get(0)), 10);
        if (steps.size() > 1) {
            UI.add(card, UI.text(this, "Or another subject", 13, UI.MUTED, UI.SEMI), 12);
        }
        for (StudyGuide.Step step : steps.subList(1, steps.size())) {
            card.addView(smallStep(step));
        }
        final StudyGuide.Resume resume = StudyGuide.resume(bank, progress, steps);
        if (resume != null) {
            String detail = Subjects.label(resume.subject) + (resume.topic.isEmpty() ? "" : " · " + resume.topic) + " · " + resume.left + " questions left";
            View practice = task(R.drawable.ic_play, UI.HOVER, UI.INK2, "Continue practice", detail, null, new Runnable() {
                @Override
                public void run() {
                    Nav.practice(HomeActivity.this, resume.subject, resume.topic.isEmpty() ? null : resume.topic, PracticeSet.Mode.NEW_FIRST.name(), null, null);
                }
            });
            UI.pad(practice, 0, 10, 0, 6);
            card.addView(practice);
        }
        return card;
    }

    /** What the main button asks for: "Continue reading", "Read next" or "Practise what you read". */
    private static String action(final StudyGuide.Step step) {
        if (!step.isReading()) {
            return step.chapter == null ? "Practise" : "Practise what you read";
        }
        return step.percentRead > 0 ? "Continue reading" : "Read next";
    }

    private static String title(final StudyGuide.Step step) {
        String subject = Subjects.label(step.subject);
        return step.isReading() ? subject + " · Chapter " + step.chapter.no + ": " + step.chapter.title
                : subject + " · " + TextUtils.join(", ", step.topics);
    }

    /** How far the step is and what comes after it, for the main button. */
    private String progressLine(final StudyGuide.Step step) {
        NotesIndex.Chapter following = step.chapter == null ? null : NotesIndex.get(this).next(step.chapter);
        String nextChapter = following == null || following.isQuick() ? "" : " · then chapter " + following.no;
        if (!step.isReading()) {
            return step.answered + " of " + step.questions + " questions done" + nextChapter;
        }
        return step.percentRead + "% read" + (step.answered < step.questions ? " · then its " + step.questions + " questions" : nextChapter);
    }

    private void go(final StudyGuide.Step step) {
        if (step.isReading()) {
            Nav.chapter(this, step.chapter.key);
        } else if (step.topics.size() == 1) {
            Nav.practice(this, step.subject, step.topics.get(0), PracticeSet.Mode.NEW_FIRST.name(), null, null);
        } else {
            Nav.practiceTopics(this, step.subject, step.topics.toArray(new String[0]), step.chapter.title);
        }
    }

    private View mainStep(final StudyGuide.Step step) {
        LinearLayout button = UI.row(this);
        button.setBackground(UI.press(this, UI.rr(this, UI.INDIGO, 14), 14));
        UI.pad(button, 16, 12, 14, 14);
        button.addView(UI.iconTile(this, step.isReading() ? R.drawable.ic_book : R.drawable.ic_pen, UI.dark ? 0x1F000000 : 0x33FFFFFF, UI.CARD));
        LinearLayout texts = UI.col(this);
        texts.addView(UI.text(this, action(step), 12, UI.INDIGO_ON, UI.SEMI));
        texts.addView(UI.ellipsize(UI.lines(UI.text(this, title(step), 16, UI.CARD, UI.BOLD), 1.2f), 3));
        BarView bar = new BarView(this, UI.dark ? 0x33000000 : 0x40FFFFFF, UI.CARD);
        bar.set(step.isReading() ? step.percentRead / 100f : step.answered / (float) step.questions, UI.CARD);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(-1, UI.dp(this, 5));
        barParams.topMargin = UI.dp(this, 8);
        barParams.bottomMargin = UI.dp(this, 5);
        texts.addView(bar, barParams);
        texts.addView(UI.ellipsize(UI.text(this, progressLine(step), 12, UI.INDIGO_ON, UI.REG), 2));
        LinearLayout.LayoutParams textParams = UI.lpW(1);
        textParams.leftMargin = UI.dp(this, 12);
        button.addView(texts, textParams);
        LinearLayout.LayoutParams arrowParams = new LinearLayout.LayoutParams(UI.dp(this, 22), UI.dp(this, 22));
        arrowParams.leftMargin = UI.dp(this, 10);
        button.addView(UI.icon(this, R.drawable.ic_arrow, UI.CARD, 22), arrowParams);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(final View view) {
                go(step);
            }
        });
        return button;
    }

    private View smallStep(final StudyGuide.Step step) {
        String detail = (step.isReading() ? "Read" : "Practise") + " · exam: " + step.state.share + " questions · " + step.state.seenPercent() + "% done";
        View row = task(step.isReading() ? R.drawable.ic_book : R.drawable.ic_pen, step.isReading() ? UI.INDIGO_SOFT : UI.CORRECT_BG,
                step.isReading() ? UI.INDIGO : UI.CORRECT, title(step), detail, null, new Runnable() {
            @Override
            public void run() {
                go(step);
            }
        });
        UI.pad(row, 0, 10, 0, 10);
        return row;
    }

    /**
     * Picks the test for today's plan: the next mock once its planned day has come, otherwise the first other test not
     * yet taken.
     *
     * @return The test, or null when every test is taken
     */
    private static Paper nextTest(final Bank bank, final Progress progress) {
        LocalDate today = LocalDate.now(progress.zone);
        MockPlan mocks = new MockPlan(bank, progress, today);
        LocalDate due = mocks.date(mocks.nextNumber());
        boolean isMockDue = due != null && !due.isAfter(today);
        for (Paper paper : bank.papers(progress.exam)) {
            MockSession session = progress.mocks.get(paper.id);
            boolean isTaken = session != null && session.submitted;
            if (!isTaken && (isMockDue ? paper.mockNumber() == mocks.nextNumber() : !paper.isMock())) {
                return paper;
            }
        }
        return null;
    }

    private View task(int icon, int bg, int fg, String title, String sub, String pill, final Runnable go) {
        LinearLayout r = UI.row(this);
        UI.pad(r, 14, 12, 14, 12);
        r.setMinimumHeight(UI.dp(this, 44));
        r.addView(UI.iconTile(this, icon, bg, fg));
        LinearLayout t = UI.col(this);
        t.addView(UI.ellipsize(UI.lines(UI.text(this, title, 15, UI.INK, UI.BOLD), 1.2f), 2));
        t.addView(UI.ellipsize(UI.lines(UI.text(this, sub, 13, UI.MUTED, UI.REG), 1.15f), 2));
        LinearLayout.LayoutParams tl = UI.lpW(1);
        tl.leftMargin = UI.dp(this, 12);
        r.addView(t, tl);
        if (pill != null) {
            TextView pl = UI.pill(this, pill, 12, UI.SAFFRON_BG, UI.SAFFRON_INK);
            LinearLayout.LayoutParams pll = new LinearLayout.LayoutParams(-2, -2);
            pll.leftMargin = UI.dp(this, 8);
            r.addView(pl, pll);
        }
        if (go != null) {
            r.setBackground(UI.press(this, UI.rr(this, 0, 14), 14));
            r.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    go.run();
                }
            });
        }
        return r;
    }
}
