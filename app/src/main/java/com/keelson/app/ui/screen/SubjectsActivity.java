package com.keelson.app.ui.screen;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.keelson.app.R;
import com.keelson.app.data.Bank;
import com.keelson.app.data.BankStore;
import com.keelson.app.data.Subjects;
import com.keelson.app.exam.PracticeSet;
import com.keelson.app.exam.Stats;
import com.keelson.app.ui.BaseActivity;
import com.keelson.app.ui.Guide;
import com.keelson.app.ui.Nav;
import com.keelson.app.ui.TabBar;
import com.keelson.app.ui.UI;
import com.keelson.app.ui.widget.BarView;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/** Subjects (board 2): topic search, quick mixed set, and every subject with its mastery bar. */
public class SubjectsActivity extends BaseActivity {
    private String query = "";
    private LinearLayout list;
    private View quickCard;
    private Bank bank;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        bank = BankStore.get(this);
        LinearLayout body = UI.col(this);
        UI.pad(body, 20, 14, 20, 16);
        setScreen(body, TabBar.SUBJECTS, true);

        List<String> subjects = bank.subjects(progress().exam);
        String total = String.format(Locale.US, "%,d", bank.all().size());
        UI.add(body, UI.titleRow(this, "Subjects", total + " questions · " + subjects.size() + (subjects.size() == 1 ? " subject" : " subjects")), 0);

        LinearLayout search = UI.row(this);
        search.setBackground(UI.outline(this, UI.CARD, 12, UI.LINE, 1));
        UI.pad(search, 12, 0, 12, 0);
        search.addView(UI.icon(this, R.drawable.ic_search, UI.MUTED, 18));
        EditText input = new EditText(this);
        input.setHint("Find a topic");
        input.setHintTextColor(UI.nt(0xFF9A948A));
        input.setTextColor(UI.INK);
        input.setTypeface(UI.REG);
        input.setTextSize(15);
        input.setBackground(null);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setContentDescription("Find a topic");
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
        il.leftMargin = UI.dp(this, 8);
        search.addView(input, il);
        search.setLayoutParams(new LinearLayout.LayoutParams(-1, UI.dp(this, 44)));
        UI.add(body, search, 14);
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override
            public void afterTextChanged(Editable e) {
                query = e.toString().trim();
                render();
            }
        });

        LinearLayout quick = UI.row(this);
        quick.setBackground(UI.press(this, UI.rr(this, UI.INDIGO_SOFT, 16), 16));
        UI.pad(quick, 14, 12, 14, 12);
        FrameLayout tile = new FrameLayout(this);
        tile.setBackground(UI.rr(this, UI.INDIGO, 12));
        tile.addView(UI.icon(this, R.drawable.ic_shuffle, UI.CARD, 20), new FrameLayout.LayoutParams(UI.dp(this, 20), UI.dp(this, 20), Gravity.CENTER));
        quick.addView(tile, new LinearLayout.LayoutParams(UI.dp(this, 40), UI.dp(this, 40)));
        LinearLayout qt = UI.col(this);
        qt.addView(UI.text(this, "Quick 10: mixed", 16, UI.INK, UI.BOLD));
        qt.addView(UI.text(this, "From all subjects, more from your weak topics", 13, UI.nt(0xFF4A4640), UI.REG));
        LinearLayout.LayoutParams ql = UI.lpW(1);
        ql.leftMargin = ql.rightMargin = UI.dp(this, 12);
        quick.addView(qt, ql);
        quick.addView(UI.icon(this, R.drawable.ic_chevron, UI.INDIGO, 20));
        quick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Nav.practice(SubjectsActivity.this, null, null, PracticeSet.Mode.QUICK.name(), null, "Quick 10");
            }
        });
        UI.add(body, quick, 14);
        quickCard = quick;

        list = UI.col(this);
        UI.add(body, list, 14);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        list.removeAllViews();
        if (!query.isEmpty()) {
            renderSearch();
            return;
        }
        long delay = 0;
        LinearLayout card = UI.card(this, 16);
        UI.pad(card, 0, 6, 0, 6);
        for (String code : bank.subjects(progress().exam)) {
            card.addView(subjectRow(code, delay));
            delay += 40;
        }
        UI.add(list, card, 0);
        Guide.show(this, "subjects",
                Guide.step(quickCard, "Quick 10",
                        "For days with little time: 10 questions from all subjects, with more from your weak topics."));
    }

    private View subjectRow(final String code, long delay) {
        LinearLayout row = UI.col(this);
        UI.pad(row, 14, 8, 14, 8);
        row.setMinimumHeight(UI.dp(this, 44));
        row.setBackground(UI.press(this, UI.rr(this, 0, 0), 0));
        float m = PracticeSet.mastery(bank.bySubject(code), progress());
        int pct = Math.round(m * 100);
        LinearLayout top = UI.row(this);
        top.addView(UI.text(this, Subjects.name(code), 15, UI.INK, UI.SEMI), UI.lpW(1));
        top.addView(UI.text(this, Stats.percentOrDash(pct, Stats.attempts(bank.bySubject(code), progress())[1]), 15, UI.INK, UI.BOLD));
        row.addView(top);
        LinearLayout bottom = UI.row(this);
        BarView bar = new BarView(this, UI.LINE_SOFT, pct < 40 ? UI.WEAK : UI.INDIGO);
        bar.set(m, pct < 40 ? UI.WEAK : UI.INDIGO);
        bottom.addView(bar, new LinearLayout.LayoutParams(0, UI.dp(this, 6), 1));
        TextView count = UI.text(this, bank.bySubject(code).size() + " questions", 12, UI.MUTED, UI.REG);
        count.setGravity(Gravity.END);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(UI.sp(this, 100), ViewGroup.LayoutParams.WRAP_CONTENT);
        cl.leftMargin = UI.dp(this, 8);
        bottom.addView(count, cl);
        LinearLayout.LayoutParams bl = UI.matchWrap();
        bl.topMargin = UI.dp(this, 4);
        row.addView(bottom, bl);
        bar.grow(0, delay, 900);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = Nav.intent(SubjectsActivity.this, "TopicActivity");
                i.putExtra("subject", code);
                Nav.open(SubjectsActivity.this, i);
            }
        });
        return row;
    }

    private static String norm(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
    }

    private void renderSearch() {
        String q = norm(query);
        LinearLayout card = UI.card(this, 16);
        UI.pad(card, 0, 6, 0, 6);
        int found = 0;
        for (final String code : bank.subjects(progress().exam)) {
            for (final String topic : bank.topics(code)) {
                if (!norm(topic).contains(q)) continue;
                LinearLayout row = UI.col(this);
                UI.pad(row, 14, 8, 14, 8);
                row.setMinimumHeight(UI.dp(this, 44));
                row.setBackground(UI.press(this, UI.rr(this, 0, 0), 0));
                row.addView(UI.text(this, topic, 15, UI.INK, UI.SEMI));
                row.addView(UI.text(this, Subjects.label(code) + " · " + bank.byTopic(code, topic).size() + " questions", 12, UI.MUTED, UI.REG));
                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Nav.practice(SubjectsActivity.this, code, topic, PracticeSet.Mode.NEW_FIRST.name(), null, null);
                    }
                });
                card.addView(row);
                found++;
            }
        }
        if (found == 0) {
            TextView none = UI.text(this, "“" + query + "” matches no topic", 15, UI.INK2, UI.REG);
            UI.pad(none, 14, 10, 14, 10);
            card.addView(none);
        }
        UI.add(list, card, 0);
    }
}
