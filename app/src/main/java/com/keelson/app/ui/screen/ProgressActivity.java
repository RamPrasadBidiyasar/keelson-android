package com.keelson.app.ui.screen;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.keelson.app.R;
import com.keelson.app.data.Bank;
import com.keelson.app.exam.StudyGuide;
import com.keelson.app.data.Subjects;
import com.keelson.app.data.NotesIndex;
import com.keelson.app.data.BankStore;
import com.keelson.app.data.Question;
import com.keelson.app.exam.MockSession;
import com.keelson.app.exam.ProgressStats;
import com.keelson.app.exam.Scoring;
import com.keelson.app.exam.Stats;
import com.keelson.app.exam.Weakest;
import com.keelson.app.store.Progress;
import com.keelson.app.ui.Anim;
import com.keelson.app.ui.BaseActivity;
import com.keelson.app.ui.Guide;
import com.keelson.app.ui.Nav;
import com.keelson.app.ui.TabBar;
import com.keelson.app.ui.UI;
import com.keelson.app.ui.widget.BarView;
import com.keelson.app.ui.widget.RingView;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Progress (board 10): readiness ring, streak calendar, XP bars, totals and the next milestones. */
public class ProgressActivity extends BaseActivity {
    private static final String[] WEEKDAYS = {"M", "T", "W", "T", "F", "S", "S"};
    private static final String[] MONTHS = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
    private static final int SOFT_BAR = 0xFFB9BBEA;

    private LinearLayout body;
    private boolean month;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        body = UI.col(this);
        UI.pad(body, 20, 14, 20, 16);
        setScreen(body, TabBar.PROGRESS, true);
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
        com.keelson.app.exam.Plan.syncAutoGoal(p, bank.all());
        long now = System.currentTimeMillis();
        long today = p.epochDay(now);

        LinearLayout head = UI.row(this);
        head.addView(UI.text(this, "Progress", 26, UI.INK, UI.BOLD), UI.lpW(1));
        FrameLayout gear = new FrameLayout(this);
        gear.setBackground(UI.press(this, UI.rr(this, UI.HOVER, 12), 12));
        gear.addView(UI.icon(this, R.drawable.ic_gear, UI.INK, 22), new FrameLayout.LayoutParams(UI.dp(this, 22), UI.dp(this, 22), Gravity.CENTER));
        gear.setContentDescription("Settings");
        gear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Nav.open(ProgressActivity.this, "SettingsActivity");
            }
        });
        head.addView(gear, new LinearLayout.LayoutParams(UI.dp(this, 44), UI.dp(this, 44)));
        UI.add(body, head, 0);

        List<View> cards = new ArrayList<>();
        cards.add(readiness(p, bank));
        cards.add(subjects(p, bank));
        cards.add(streak(p, today));
        cards.add(xp(p, today));
        cards.add(totals(p, bank));
        cards.add(milestones(p, bank));
        for (View v : cards) UI.add(body, v, 14);
        Guide.show(this, "progress",
                Guide.step(cards.get(1), "Progress by subject",
                        "Subjects with more exam questions are at the top. Tap a subject to practise it."),
                Guide.step(gear, "Settings",
                        "The daily goal, reminder times, colours and the progress report are here."));
        Anim.stagger(70, cards.toArray(new View[0]));
    }

    /** The lighter shade of the main colour, for days with some practice and earlier bars. */
    private static int softBar() {
        return UI.dark ? UI.NAVY_TRACK : UI.br(SOFT_BAR);
    }

    private LinearLayout card() {
        LinearLayout c = UI.card(this, 18);
        UI.pad(c, 16, 14, 16, 14);
        return c;
    }

    private View readiness(Progress p, Bank bank) {
        int coverage = Weakest.coverage(bank, p);
        List<Question> mcqs = bank.all();
        int[] at = Stats.attempts(mcqs, p);
        double acc = at[1] == 0 ? Double.NaN : at[0] / (double) at[1];
        List<MockSession> done = p.submittedMocks();
        double avg = Double.NaN;
        int k = Math.min(3, done.size());
        if (k > 0) {
            double sum = 0;
            for (int i = done.size() - k; i < done.size(); i++) sum += percent(bank, done.get(i));
            avg = sum / k;
        }
        int score = ProgressStats.readiness(coverage / 100.0, acc, avg);

        LinearLayout c = card();
        c.setOrientation(LinearLayout.HORIZONTAL);
        c.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout ringBox = new FrameLayout(this);
        RingView ring = new RingView(this, UI.LINE_SOFT, UI.INDIGO, 9);
        ringBox.addView(ring, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout mid = UI.col(this);
        mid.setGravity(Gravity.CENTER);
        TextView n = UI.text(this, String.valueOf(score), 24, UI.INK, UI.BOLD);
        n.setIncludeFontPadding(false);
        mid.addView(n, new LinearLayout.LayoutParams(-2, -2));
        mid.addView(UI.text(this, "/ 100", 11, UI.MUTED, UI.REG), new LinearLayout.LayoutParams(-2, -2));
        ringBox.addView(mid, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        ringBox.setContentDescription("Exam readiness " + score + " / 100");
        c.addView(ringBox, new LinearLayout.LayoutParams(UI.dp(this, 88), UI.dp(this, 88)));
        ring.setProgress(score / 100f, true);
        Anim.countUp(n, "", score, "");

        LinearLayout t = UI.col(this);
        t.addView(UI.text(this, "Exam readiness", 17, UI.INK, UI.BOLD));
        StringBuilder line = new StringBuilder("Syllabus ").append(coverage).append("% · accuracy ").append(Stats.accuracy(at[0], at[1]));
        if (k > 0) line.append(" · last ").append(k == 1 ? "test" : k + " tests, average").append(' ').append(Math.round(avg)).append('%');
        t.addView(UI.lines(UI.text(this, line, 13, UI.INK2, UI.REG), 1.3f));
        String trend;
        if (done.size() >= 2) {
            long d = Math.round(percent(bank, done.get(done.size() - 1)) - percent(bank, done.get(done.size() - 2)));
            trend = (d >= 0 ? "▲ " : "▼ ") + Math.abs(d) + "% against the test before";
            TextView tr = UI.text(this, trend, 13, d >= 0 ? UI.CORRECT_INK : UI.WRONG_INK, UI.BOLD);
            UI.add(t, tr, 2);
        } else {
            int week = 0;
            for (int x : ProgressStats.xpByWeek(p, p.epochDay(System.currentTimeMillis()), 1)) week += x;
            if (week > 0) UI.add(t, UI.text(this, "This week " + week + " XP", 13, UI.CORRECT_INK, UI.BOLD), 2);
        }
        LinearLayout.LayoutParams tl = UI.lpW(1);
        tl.leftMargin = UI.dp(this, 16);
        c.addView(t, tl);
        return c;
    }

    private static double percent(final Bank bank, final MockSession session) {
        return Scoring.score(bank.asTaken(session.paper, session.questionIds), session.answers).percent();
    }

    /** "Progress by subject": every subject, biggest exam share first, with how much is done and how well. */
    private View subjects(Progress p, Bank bank) {
        LinearLayout c = card();
        c.addView(UI.text(this, "Progress by subject", 17, UI.INK, UI.BOLD));
        TextView hint = UI.lines(UI.text(this, "More exam questions first · tap to practise", 13, UI.MUTED, UI.REG), 1.2f);
        LinearLayout.LayoutParams hl = UI.matchWrap();
        hl.bottomMargin = UI.dp(this, 6);
        c.addView(hint, hl);
        List<StudyGuide.SubjectState> all = StudyGuide.subjects(bank, p, NotesIndex.get(this));
        for (final StudyGuide.SubjectState s : all) {
            LinearLayout row = UI.col(this);
            UI.pad(row, 0, 7, 0, 7);
            row.setBackground(UI.press(this, UI.rr(this, 0, 10), 10));
            LinearLayout top = UI.row(this);
            top.addView(UI.ellipsize(UI.lines(UI.text(this, Subjects.label(s.code), 15, UI.INK, UI.BOLD), 1.3f), 1), UI.lpW(1));
            top.addView(UI.lines(UI.text(this, s.seenPercent() + "% done", 13, s.seen == 0 ? UI.MUTED : UI.INK, UI.BOLD), 1.3f));
            row.addView(top);
            BarView bar = new BarView(this, UI.LINE_SOFT, UI.INDIGO);
            float acc = Stats.ratio(s.right, s.tries);
            bar.set(s.seenPercent() / 100f, acc < 0 ? UI.INDIGO : acc >= .7f ? UI.CORRECT : acc >= .5f ? UI.SAFFRON : UI.WRONG);
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, UI.dp(this, 6));
            bl.topMargin = UI.dp(this, 4);
            row.addView(bar, bl);
            String meta = "Exam: " + s.share + " questions · right " + s.accuracy();
            if (s.chapters > 0) meta += " · chapters read " + s.chaptersRead + "/" + s.chapters;
            TextView m = UI.lines(UI.text(this, meta, 12, UI.MUTED, UI.REG), 1.3f);
            LinearLayout.LayoutParams ml = UI.matchWrap();
            ml.topMargin = UI.dp(this, 3);
            row.addView(m, ml);
            row.setContentDescription(Subjects.label(s.code) + ", " + s.seenPercent() + " percent done, " + meta);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Nav.subject(ProgressActivity.this, s.code);
                }
            });
            UI.add(c, row, 0);
        }
        return c;
    }

    private View streak(Progress p, long today) {
        LinearLayout c = card();
        LinearLayout h = UI.row(this);
        h.addView(UI.text(this, "Streak", 15, UI.INK, UI.BOLD), UI.lpW(1));
        h.addView(stat(String.valueOf(p.streak(today)), " now", UI.SAFFRON_INK));
        TextView longest = stat(String.valueOf(ProgressStats.longestStreak(p)), " longest", UI.INK);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-2, -2);
        ll.leftMargin = UI.dp(this, 12);
        h.addView(longest, ll);
        c.addView(h);
        LinearLayout names = UI.row(this);
        for (int k = 0; k < 7; k++) {
            TextView d = UI.text(this, WEEKDAYS[k], 11, UI.MUTED, UI.REG);
            d.setGravity(Gravity.CENTER);
            names.addView(d, cellLp(k, 0));
        }
        UI.add(c, names, 10);
        int[] cells = ProgressStats.calendar(p, today);
        long start = ProgressStats.calendarStart(today);
        LinearLayout grid = UI.col(this);
        for (int w = 0; w < 5; w++) {
            LinearLayout r = UI.row(this);
            for (int k = 0; k < 7; k++) {
                int i = w * 7 + k;
                long day = start + i;
                TextView cell = UI.text(this, String.valueOf(LocalDate.ofEpochDay(day).getDayOfMonth()), 11, UI.INK, UI.SEMI);
                cell.setGravity(Gravity.CENTER);
                int bg, ink;
                switch (cells[i]) {
                    case ProgressStats.MET: bg = UI.INDIGO; ink = UI.CARD; break;
                    case ProgressStats.SOME: bg = softBar(); ink = UI.INK; break;
                    case ProgressStats.FUTURE: bg = 0; ink = UI.nt(0xFF8A8478); break;
                    default: bg = UI.nt(0xFFF1ECE3); ink = UI.nt(0xFF8A8478);
                }
                if (day == today && cells[i] != ProgressStats.MET) {
                    cell.setBackground(UI.outline(this, bg == 0 ? UI.CARD : bg, 7, UI.SAFFRON, 2));
                } else if (cells[i] == ProgressStats.FUTURE) {
                    android.graphics.drawable.GradientDrawable g = UI.outline(this, UI.CARD, 7, UI.BTN_LINE, 1.5f);
                    g.setStroke(UI.dp(this, 1.5f), UI.BTN_LINE, UI.dp(this, 4), UI.dp(this, 3));
                    cell.setBackground(g);
                } else {
                    cell.setBackground(UI.rr(this, bg, 7));
                }
                cell.setTextColor(ink);
                r.addView(cell, cellLp(k, 30));
            }
            UI.add(grid, r, w == 0 ? 0 : 6);
        }
        grid.setContentDescription("Activity of the last 5 weeks; now " + p.streak(today) + " day streak");
        UI.add(c, grid, 6);
        LinearLayout legend = UI.row(this);
        legend.addView(legend(UI.INDIGO, "Goal met"));
        legend.addView(legend(softBar(), "Some practice"));
        legend.addView(legend(UI.SAFFRON, "Today"));
        UI.add(c, legend, 10);
        return c;
    }

    private LinearLayout.LayoutParams cellLp(int k, int hDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hDp == 0 ? -2 : UI.dp(this, hDp), 1);
        if (k > 0) lp.leftMargin = UI.dp(this, 6);
        return lp;
    }

    private TextView stat(String n, String label, int color) {
        android.text.SpannableStringBuilder s = new android.text.SpannableStringBuilder(n);
        s.setSpan(com.keelson.app.ui.UI.boldSpan(), 0, s.length(), 0);
        s.setSpan(new android.text.style.ForegroundColorSpan(color), 0, s.length(), 0);
        s.append(label);
        return UI.text(this, s, 13, UI.INK2, UI.REG);
    }

    private View legend(int color, String label) {
        LinearLayout r = UI.row(this);
        View sw = new View(this);
        sw.setBackground(UI.rr(this, color, 3));
        r.addView(sw, new LinearLayout.LayoutParams(UI.dp(this, 10), UI.dp(this, 10)));
        TextView t = UI.text(this, label, 12, UI.INK2, UI.REG);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
        tl.leftMargin = UI.dp(this, 4);
        tl.rightMargin = UI.dp(this, 12);
        r.addView(t, tl);
        return r;
    }

    private View xp(final Progress p, final long today) {
        LinearLayout c = card();
        LinearLayout h = UI.row(this);
        h.addView(UI.text(this, "XP", 15, UI.INK, UI.BOLD), UI.lpW(1));
        LinearLayout seg = UI.row(this);
        seg.setBackground(UI.rr(this, UI.CHIP_BG, 10));
        UI.pad(seg, 3, 3, 3, 3);
        seg.addView(segment("7 days", !month));
        seg.addView(segment("4 weeks", month));
        h.addView(seg);
        c.addView(h);
        int[] v;
        String[] labels;
        String note;
        if (!month) {
            v = ProgressStats.xpByDay(p, today, 7);
            labels = new String[7];
            for (int k = 0; k < 7; k++) labels[k] = WEEKDAYS[LocalDate.ofEpochDay(today - 6 + k).getDayOfWeek().getValue() - 1];
            int[] w = ProgressStats.xpByWeek(p, today, 2);
            note = "This week " + w[1] + " XP";
            if (w[0] > 0) {
                int pct = Math.round((w[1] - w[0]) * 100f / w[0]);
                note += " · against last week: " + Math.abs(pct) + "% " + (pct >= 0 ? "more" : "less");
            }
        } else {
            v = ProgressStats.xpByWeek(p, today, 4);
            labels = new String[4];
            int sum = 0;
            for (int k = 0; k < 4; k++) {
                LocalDate s = LocalDate.ofEpochDay(today - 27 + k * 7);
                labels[k] = s.getDayOfMonth() + " " + MONTHS[s.getMonthValue() - 1];
                sum += v[k];
            }
            note = "Last 4 weeks: " + sum + " XP";
        }
        TextView n = UI.text(this, note, 13, UI.INK2, UI.REG);
        UI.add(c, n, 4);
        int max = 1;
        for (int x : v) max = Math.max(max, x);
        LinearLayout bars = UI.row(this);
        bars.setGravity(Gravity.BOTTOM);
        for (int k = 0; k < v.length; k++) {
            LinearLayout col = UI.col(this);
            col.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
            col.addView(UI.text(this, String.valueOf(v[k]), 11, UI.INK2, UI.SEMI), new LinearLayout.LayoutParams(-2, -2));
            View bar = new View(this);
            float top = UI.dp(this, 6), bottom = UI.dp(this, 3);
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setColor(k == v.length - 1 ? UI.INDIGO : softBar());
            g.setCornerRadii(new float[]{top, top, top, top, bottom, bottom, bottom, bottom});
            bar.setBackground(g);
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, Math.max(UI.dp(this, 2), Math.round(UI.dp(this, 74) * v[k] / (float) max)));
            bl.topMargin = bl.bottomMargin = UI.dp(this, 4);
            col.addView(bar, bl);
            col.addView(UI.text(this, labels[k], 11, UI.MUTED, UI.REG), new LinearLayout.LayoutParams(-2, -2));
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -1, 1);
            if (k > 0) cl.leftMargin = UI.dp(this, 8);
            bars.addView(col, cl);
            Anim.grow(bar, true, 0, k * 40L, 800);
        }
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, UI.dp(this, 120));
        bl.topMargin = UI.dp(this, 10);
        c.addView(bars, bl);
        return c;
    }

    private View segment(String label, final boolean on) {
        TextView t = UI.text(this, label, 13, on ? UI.INK : UI.INK2, UI.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(UI.dp(this, 30));
        UI.pad(t, 12, 4, 12, 4);
        if (on) {
            t.setBackground(UI.rr(this, UI.CARD, 8));
            t.setElevation(UI.dp(this, 1));
        }
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (on) return;
                month = !month;
                render();
            }
        });
        return t;
    }

    private View totals(Progress p, Bank bank) {
        LinearLayout r = UI.row(this);
        int total = bank.all().size();
        r.addView(tile(String.format(Locale.US, "%,d", Stats.solved(bank.all(), p)), "questions solved (of " + String.format(Locale.US, "%,d", total) + ")"), UI.lpW(1));
        int secs = 0;
        for (Progress.Day d : p.days.values()) secs += d.secs;
        String time = secs >= 3600 ? (secs / 3600) + " hours" : (secs / 60) + " min";
        LinearLayout.LayoutParams lp = UI.lpW(1);
        lp.leftMargin = UI.dp(this, 10);
        r.addView(tile(time, "total practice time"), lp);
        return r;
    }

    private View tile(String big, String label) {
        LinearLayout t = UI.card(this, 18);
        UI.pad(t, 14, 12, 14, 12);
        t.addView(UI.text(this, big, 22, UI.INK, UI.BOLD));
        t.addView(UI.lines(UI.text(this, label, 12, UI.MUTED, UI.REG), 1.2f));
        return t;
    }

    private View milestones(Progress p, Bank bank) {
        LinearLayout c = card();
        c.addView(UI.text(this, "Next milestones", 15, UI.INK, UI.BOLD));
        int done = Stats.solved(bank.all(), p), total = bank.all().size();
        int next = ProgressStats.nextMilestone(done, total);
        UI.add(c, milestone(String.format(Locale.US, "Solve %,d questions", next),
                String.format(Locale.US, "%,d / %,d", Math.min(done, next), next), Math.min(1f, done / (float) next)), 8);
        int submitted = p.mocksDone(), papers = bank.papers(p.exam).size();
        UI.add(c, milestone("Take all " + papers + " tests", Math.min(submitted, papers) + " / " + papers, Math.min(1f, submitted / (float) papers)), 10);
        return c;
    }

    private View milestone(String label, String value, float f) {
        LinearLayout col = UI.col(this);
        LinearLayout r = UI.row(this);
        r.addView(UI.text(this, label, 14, UI.INK, UI.REG), UI.lpW(1));
        r.addView(UI.text(this, value, 14, UI.INK, UI.BOLD));
        col.addView(r);
        BarView bar = new BarView(this, UI.INDIGO_SOFT, UI.INDIGO);
        bar.set(f, UI.INDIGO);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, UI.dp(this, 8));
        bl.topMargin = UI.dp(this, 6);
        col.addView(bar, bl);
        bar.grow(0, 200, 900);
        return col;
    }
}
