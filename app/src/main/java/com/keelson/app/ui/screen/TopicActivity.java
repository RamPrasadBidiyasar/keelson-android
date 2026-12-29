package com.keelson.app.ui.screen;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.keelson.app.R;
import com.keelson.app.data.Bank;
import com.keelson.app.data.BankStore;
import com.keelson.app.data.Question;
import com.keelson.app.data.Subjects;
import com.keelson.app.exam.PracticeSet;
import com.keelson.app.exam.Stats;
import com.keelson.app.store.Progress;
import com.keelson.app.ui.BaseActivity;
import com.keelson.app.ui.Guide;
import com.keelson.app.ui.Nav;
import com.keelson.app.ui.UI;
import java.util.List;

/**
 * Topic (board 3): one subject's practice modes and topics with 0–5 level dots.
 */
public class TopicActivity extends BaseActivity {
    private static final String[][] MODES = {
            {"learn", "Learn", "Explanation after each answer, no timer"},
            {"timed", "Timed 20", "72 seconds a question, explanations at the end"},
            {"hard", "Hard ones", "Only questions of the highest level"},
            {"past", "Past papers", "Real RPSC questions, 2011 to 2024"},
    };
    private static final int PAST_CAP = 50;

    private String subject, mode = "learn";
    private Bank bank;
    private LinearLayout body, modes, topics;
    private TextView cta, masteryText;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        subject = getIntent().getStringExtra("subject");
        bank = BankStore.get(this);
        buildSubject();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (topics != null) renderTopics();
    }

    private void buildSubject() {
        LinearLayout root = UI.col(this);
        root.setBackgroundColor(UI.PAPER);
        body = UI.col(this);
        UI.pad(body, 20, 18, 20, 12);
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        UI.add(body, UI.backLink(this, "Subjects"), 0);
        LinearLayout head = UI.row(this);
        LinearLayout ht = UI.col(this);
        ht.addView(UI.lines(UI.text(this, Subjects.name(subject), 25, UI.INK, UI.BOLD), 1.1f));
        int share = Subjects.examShare(subject);
        String meta = bank.bySubject(subject).size() + " questions · " + bank.topics(subject).size() + " topics"
                + (share > 0 ? " · about " + share + " in the exam" : "");
        ht.addView(UI.text(this, meta, 13, UI.MUTED, UI.REG));
        head.addView(ht, UI.lpW(1));
        LinearLayout mb = UI.col(this);
        mb.setGravity(Gravity.CENTER_HORIZONTAL);
        masteryText = UI.text(this, "", 24, UI.INDIGO, UI.BOLD);
        mb.addView(masteryText, new LinearLayout.LayoutParams(-2, -2));
        mb.addView(UI.text(this, "mastery", 12, UI.MUTED, UI.REG), new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-2, -2);
        ml.leftMargin = UI.dp(this, 12);
        head.addView(mb, ml);
        UI.add(body, head, 14);

        modes = UI.col(this);
        UI.add(body, modes, 14);

        topics = UI.card(this, 16);
        UI.pad(topics, 0, 6, 0, 6);
        UI.add(body, topics, 14);

        LinearLayout bar = UI.row(this);
        UI.pad(bar, 20, 12, 20, 20);
        bar.setBackgroundColor(UI.PAPER);
        FrameLayout notes = new FrameLayout(this);
        notes.setBackground(UI.press(this, UI.outline(this, UI.CARD, 14, UI.BTN_LINE, 1.5f), 14));
        notes.addView(UI.icon(this, R.drawable.ic_book, UI.INK, 22), new FrameLayout.LayoutParams(UI.dp(this, 22), UI.dp(this, 22), Gravity.CENTER));
        notes.setContentDescription("Read the notes");
        notes.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Nav.notesFor(TopicActivity.this, subject, null);
            }
        });
        bar.addView(notes, new LinearLayout.LayoutParams(UI.dp(this, 52), UI.dp(this, 52)));
        Guide.show(this, "topic",
                Guide.step(modes, "Choose how to practise",
                        "'Learn' explains after every answer. 'Timed 20' trains exam speed. 'Past papers' has the real RPSC questions."),
                Guide.step(notes, "Notes of this subject",
                        "This book button opens the notes of the subject. Read the notes first, then practise the same topic."));
        cta = UI.button(this, "", UI.INDIGO, UI.CARD);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, UI.dp(this, 52), 1);
        cl.leftMargin = UI.dp(this, 10);
        bar.addView(cta, cl);
        cta.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                start(null);
            }
        });
        root.addView(bar);
        setContentView(root);
        renderModes();
    }

    private int pastCount() {
        return Math.min(PAST_CAP, PracticeSet.build(bank.bySubject(subject), progress(), PAST_CAP, PracticeSet.Mode.PAST_ONLY, 1, 0).size());
    }

    private void renderModes() {
        modes.removeAllViews();
        LinearLayout row = null;
        for (int k = 0; k < MODES.length; k++) {
            final String[] m = MODES[k];
            if (k % 2 == 0) {
                row = UI.row(this);
                row.setGravity(Gravity.TOP);
                UI.add(modes, row, 10);
            }
            boolean on = m[0].equals(mode);
            LinearLayout b = UI.col(this);
            b.setBackground(UI.press(this, UI.outline(this, on ? UI.INDIGO_BG : UI.CARD, 14, on ? UI.INDIGO : UI.LINE, 1.5f), 14));
            UI.pad(b, 12, 10, 12, 10);
            b.addView(UI.text(this, m[1], 15, UI.INK, UI.BOLD));
            b.addView(UI.lines(UI.text(this, m[2], 12, UI.INK2, UI.REG), 1.1f));
            b.setTranslationY(on ? -UI.dp(this, 1) : 0);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    mode = m[0];
                    renderModes();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
            if (k % 2 == 1) lp.leftMargin = UI.dp(this, 10);
            row.addView(b, lp);
        }
        String label;
        switch (mode) {
            case "timed": label = "Start timed · " + PracticeSet.TIMED_SIZE + " questions"; break;
            case "hard": label = "Hard ones · " + PracticeSet.SIZE + " questions"; break;
            case "past": label = "Past papers · " + pastCount() + " questions"; break;
            default: label = "Start learning · " + PracticeSet.SIZE + " questions"; break;
        }
        cta.setText(label);
        UI.withArrow(cta);
    }

    /** Starts practice in the chosen mode, for one topic or (topic == null) the whole subject. */
    private void start(String topic) {
        switch (mode) {
            case "timed":
                Nav.practice(this, subject, topic, PracticeSet.Mode.NEW_FIRST.name(), null, null, true, 0);
                break;
            case "hard":
                Nav.practice(this, subject, topic, PracticeSet.Mode.HARD_ONLY.name(), null, null);
                break;
            case "past":
                Nav.practice(this, subject, topic, PracticeSet.Mode.PAST_ONLY.name(), null, null, false, PAST_CAP);
                break;
            default:
                Nav.practice(this, subject, topic, PracticeSet.Mode.NEW_FIRST.name(), null, null);
                break;
        }
    }

    private void renderTopics() {
        Progress p = progress();
        masteryText.setText(Math.round(PracticeSet.mastery(bank.bySubject(subject), p) * 100) + "%");
        topics.removeAllViews();
        LinearLayout h = UI.row(this);
        UI.pad(h, 14, 6, 14, 4);
        TextView a = UI.text(this, "Topic", 12, UI.MUTED, UI.BOLD);
        a.setLetterSpacing(.04f);
        h.addView(a, UI.lpW(1));
        TextView b = UI.text(this, "Level 0–5", 12, UI.MUTED, UI.BOLD);
        b.setLetterSpacing(.04f);
        h.addView(b);
        topics.addView(h);
        for (final String topic : bank.topics(subject)) {
            List<Question> qs = bank.byTopic(subject, topic);
            int count = PracticeSet.available(qs, p).size();
            int[] at = Stats.attempts(qs, p);
            String meta;
            if (subject.equals(p.lastSubject) && topic.equals(p.lastTopic)) meta = count + " questions · in progress";
            else if (at[1] == 0) meta = count + " questions · not started";
            else meta = count + " questions · " + Stats.accuracy(at[0], at[1]) + " right";
            int level = at[1] == 0 ? 0 : PracticeSet.level(PracticeSet.mastery(qs, p));
            LinearLayout row = UI.row(this);
            UI.pad(row, 14, 9, 14, 9);
            row.setMinimumHeight(UI.dp(this, 44));
            row.setBackground(UI.press(this, UI.rr(this, 0, 0), 0));
            LinearLayout t = UI.col(this);
            t.addView(UI.text(this, topic, 15, UI.INK, UI.SEMI));
            t.addView(UI.text(this, meta, 12, UI.MUTED, UI.REG));
            row.addView(t, UI.lpW(1));
            LinearLayout dots = UI.row(this);
            dots.setContentDescription("Level " + level + " / 5");
            for (int d = 0; d < 5; d++) {
                View dot = new View(this);
                dot.setBackground(UI.rr(this, d < level ? UI.INDIGO : UI.BTN_LINE, 4));
                LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(UI.dp(this, 8), UI.dp(this, 8));
                if (d > 0) dl.leftMargin = UI.dp(this, 3);
                dots.addView(dot, dl);
            }
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-2, -2);
            dlp.leftMargin = UI.dp(this, 12);
            row.addView(dots, dlp);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    start(topic);
                }
            });
            topics.addView(row);
        }
    }
}
