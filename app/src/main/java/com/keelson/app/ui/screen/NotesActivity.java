package com.keelson.app.ui.screen;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.keelson.app.data.Bank;
import com.keelson.app.data.BankStore;
import com.keelson.app.data.NotesIndex;
import com.keelson.app.data.NotesSearch;
import com.keelson.app.data.Question;
import com.keelson.app.data.Subjects;
import com.keelson.app.exam.PracticeSet;
import com.keelson.app.exam.Stats;
import com.keelson.app.store.Progress;
import com.keelson.app.ui.BaseActivity;
import com.keelson.app.ui.Guide;
import com.keelson.app.ui.Nav;
import com.keelson.app.ui.TabBar;
import com.keelson.app.ui.UI;
import com.keelson.app.ui.widget.BarView;
import java.util.List;

/** Notes (board 5): subject chips, "Continue reading", and the chapters with reading state. */
public class NotesActivity extends BaseActivity {

    /** Shorter words would be found nearly everywhere. */
    private static final int SEARCH_MIN = 2;
    private NotesIndex index;
    private Bank bank;
    private String subject;
    private LinearLayout content;
    private String query = "";
    private NotesSearch search;
    private int chipsScrollX;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        index = NotesIndex.get(this);
        bank = BankStore.get(this);
        Progress p = progress();
        subject = getIntent().getStringExtra("subject");
        if (subject == null || index.chapters(subject).isEmpty()) {
            NotesIndex.Chapter last = index.byKey(p.lastNote);
            subject = last != null ? last.subject : index.subjects().get(0);
        }
        LinearLayout body = UI.col(this);
        UI.pad(body, 20, 14, 20, 16);
        setScreen(body, TabBar.SUBJECTS, true);
        UI.add(body, UI.titleRow(this, "Notes", readingCount() + " chapters · offline"), 0);
        UI.add(body, searchField(), 14);
        content = UI.col(this);
        UI.add(body, content, 14);
        String topic = getIntent().getStringExtra("topic");
        if (state == null && topic != null) openTopic(topic);
    }

    /** From the "Notes:" link in Practice: straight to the chapter that teaches this topic, if one does. */
    private void openTopic(String topic) {
        NotesIndex.Chapter c = index.chapterFor(subject, topic);
        if (c != null) open(c);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        content.removeAllViews();
        if (!query.isEmpty()) {
            showHits();
            return;
        }
        if (index.subjects().size() > 1) {
            UI.add(content, chips(), 0);
        }
        UI.add(content, continueCard(), 14);
        View chapters = chapterList();
        UI.add(content, chapters, 14);
        Guide.show(this, "notes",
                Guide.step(chapters, "Read a chapter", "Tap a chapter to read it. The app remembers how far you have read, and all notes open without internet."));
    }

    private View searchField() {
        EditText input = new EditText(this);
        input.setHint("Search in the notes");
        input.setHintTextColor(UI.MUTED);
        input.setTextColor(UI.INK);
        input.setTypeface(UI.REG);
        input.setTextSize(15);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setBackground(UI.outline(this, UI.CARD, 12, UI.LINE, 1));
        UI.pad(input, 14, 0, 14, 0);
        input.setLayoutParams(new LinearLayout.LayoutParams(-1, UI.dp(this, 44)));
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(final CharSequence text, final int start, final int count, final int after) {
            }

            @Override
            public void onTextChanged(final CharSequence text, final int start, final int before, final int count) {
            }

            @Override
            public void afterTextChanged(final Editable text) {
                String typed = text.toString().trim();
                query = typed.length() < SEARCH_MIN ? "" : typed;
                render();
            }
        });
        return input;
    }

    private void showHits() {
        if (search == null) {
            search = new NotesSearch(this, index);
        }
        LinearLayout list = UI.card(this, 16);
        UI.pad(list, 0, 6, 0, 6);
        for (final NotesSearch.Hit hit : search.find(query)) {
            LinearLayout row = UI.col(this);
            UI.pad(row, 14, 10, 14, 10);
            row.setBackground(UI.press(this, UI.rr(this, 0, 0), 0));
            row.addView(UI.lines(UI.text(this, NoteReaderActivity.chapterLabel(hit.chapter), 15, UI.INK, UI.SEMI), 1.3f));
            row.addView(UI.lines(UI.text(this, hit.excerpt, 13, UI.INK2, UI.REG), 1.35f));
            row.addView(UI.text(this, Subjects.label(hit.chapter.subject) + " · " + hit.count + (hit.count == 1 ? " place" : " places"), 12,
                    UI.MUTED, UI.REG));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(final View view) {
                    Intent intent = Nav.intent(NotesActivity.this, "NoteReaderActivity");
                    intent.putExtra("key", hit.chapter.key);
                    intent.putExtra(NoteReaderActivity.EXTRA_FIND, query);
                    Nav.open(NotesActivity.this, intent);
                }
            });
            list.addView(row);
        }
        if (list.getChildCount() == 0) {
            TextView none = UI.text(this, "Nothing found for “" + query + "”", 15, UI.INK2, UI.REG);
            UI.pad(none, 14, 10, 14, 10);
            list.addView(none);
        }
        UI.add(content, list, 0);
    }

    private View chips() {
        final HorizontalScrollView sv = new HorizontalScrollView(this);
        sv.setHorizontalScrollBarEnabled(false);
        LinearLayout r = UI.row(this);
        for (final String code : index.subjects()) {
            TextView chip = UI.chip(this, Subjects.label(code), code.equals(subject));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    chipsScrollX = sv.getScrollX();
                    subject = code;
                    render();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = UI.dp(this, 8);
            r.addView(chip, lp);
        }
        sv.addView(r);
        sv.post(new Runnable() {
            @Override
            public void run() {
                sv.scrollTo(chipsScrollX, 0);
            }
        });
        return sv;
    }

    private int readingCount() {
        int n = 0;
        for (String code : index.subjects()) for (NotesIndex.Chapter c : index.chapters(code)) if (!c.isQuick()) n++;
        return n;
    }

    private void open(NotesIndex.Chapter c) {
        Intent i = Nav.intent(this, "NoteReaderActivity");
        i.putExtra("key", c.key);
        Nav.open(this, i);
    }

    private View continueCard() {
        Progress p = progress();
        NotesIndex.Chapter c = index.byKey(p.lastNote);
        NotesIndex.Chapter following = c == null ? null : index.next(c);
        boolean isRead = c != null && NotesIndex.state(p.noteRead.get(c.key)) == NotesIndex.DONE;
        if (isRead && following != null) {
            c = following;
        }
        String title, meta;
        float frac;
        final NotesIndex.Chapter target;
        if (c == null) {
            target = firstReading(subject);
            title = "Start reading";
            meta = Subjects.label(subject) + " · from chapter 1";
            frac = 0;
        } else {
            target = c;
            Integer read = p.noteRead.get(c.key);
            title = NoteReaderActivity.chapterLabel(c);
            meta = Subjects.label(c.subject) + (read == null ? "" : " · " + read + "% read");
            frac = read == null ? 0 : read / 100f;
        }
        LinearLayout card = UI.row(this);
        card.setBackground(UI.press(this, UI.outline(this, UI.CARD, 16, UI.LINE, 1), 16));
        UI.pad(card, 14, 12, 14, 12);
        card.addView(thumb(), new LinearLayout.LayoutParams(UI.dp(this, 52), UI.dp(this, 66)));
        LinearLayout t = UI.col(this);
        t.addView(UI.text(this, isRead && following != null ? "Read next" : "Continue reading", 12, UI.MUTED, UI.SEMI));
        t.addView(UI.ellipsize(UI.text(this, title, 16, UI.INK, UI.BOLD), 2));
        t.addView(UI.ellipsize(UI.text(this, meta, 13, UI.INK2, UI.REG), 1));
        BarView bar = new BarView(this, UI.LINE_SOFT, UI.INDIGO);
        bar.set(frac, UI.INDIGO);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, UI.dp(this, 5));
        bl.topMargin = UI.dp(this, 6);
        t.addView(bar, bl);
        LinearLayout.LayoutParams tl = UI.lpW(1);
        tl.leftMargin = UI.dp(this, 14);
        card.addView(t, tl);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (target != null) open(target);
            }
        });
        return card;
    }

    /** The board's little page drawing: heading line, text lines, one highlighted line. */
    private View thumb() {
        LinearLayout th = UI.col(this);
        th.setBackground(UI.outline(this, UI.nt(0xFFF1ECE3), 6, UI.nt(0xFFE0D9CC), 1));
        UI.pad(th, 7, 8, 7, 8);
        int[][] lines = {{UI.br(0xFF3B3FB6), 70, 4}, {UI.nt(0xFFCFC7B8), 100, 3}, {UI.nt(0xFFCFC7B8), 100, 3}, {UI.dk(0xFFF2D38A), 80, 3}, {UI.nt(0xFFCFC7B8), 100, 3}};
        for (int[] l : lines) {
            View v = new View(this);
            v.setBackground(UI.rr(this, l[0], 2));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, UI.dp(this, l[2]));
            lp.width = (int) (UI.dp(this, 36) * l[1] / 100f);
            lp.bottomMargin = UI.dp(this, 4);
            th.addView(v, lp);
        }
        return th;
    }

    private NotesIndex.Chapter firstReading(String code) {
        List<NotesIndex.Chapter> chapters = index.chapters(code);
        return chapters.isEmpty() ? null : chapters.get(0);
    }

    private LinearLayout listBox(String left, String right) {
        LinearLayout box = UI.card(this, 16);
        UI.pad(box, 0, 6, 0, 6);
        LinearLayout head = UI.row(this);
        UI.pad(head, 14, 6, 14, 4);
        TextView a = UI.text(this, left, 12, UI.MUTED, UI.BOLD);
        a.setLetterSpacing(.04f);
        head.addView(a, UI.lpW(1));
        TextView b = UI.text(this, right, 12, UI.MUTED, UI.BOLD);
        b.setLetterSpacing(.04f);
        head.addView(b);
        box.addView(head);
        return box;
    }

    private View chapterList() {
        Progress p = progress();
        LinearLayout box = listBox("Chapters", "Read, then practise");
        for (NotesIndex.Chapter c : index.chapters(subject)) {
            box.addView(chapterRow(c, p));
        }
        return box;
    }

    private View chapterRow(final NotesIndex.Chapter c, Progress p) {
        Integer read = p.noteRead.get(c.key);
        int state = NotesIndex.state(read);
        int dotBg = state == NotesIndex.DONE ? UI.CORRECT : state == NotesIndex.MID ? UI.INDIGO : UI.LINE_SOFT;
        int dotFg = state == NotesIndex.TODO ? UI.INK2 : UI.CARD;
        List<Question> pool = c.topics.isEmpty() ? null : bank.byTopics(c.subject, c.topics);
        String meta;
        if (state == NotesIndex.DONE) {
            int[] at = pool == null || pool.isEmpty() ? new int[]{0, 0} : Stats.attempts(pool, p);
            meta = at[1] > 0 ? "Read · " + Stats.accuracy(at[0], at[1]) + " right" : "Read";
        } else if (state == NotesIndex.MID) {
            meta = read + "% read";
        } else {
            meta = c.description.isEmpty() ? "To read" : "To read · " + c.description;
        }
        int count = pool == null || pool.isEmpty() ? 0 : PracticeSet.available(pool, p).size();
        View.OnClickListener practise = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (c.topics.size() == 1) {
                    Nav.practice(NotesActivity.this, c.subject, c.topics.get(0), null, null, null);
                } else {
                    Nav.practiceTopics(NotesActivity.this, c.subject, c.topics.toArray(new String[0]), c.title);
                }
            }
        };
        View.OnClickListener read1 = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                open(c);
            }
        };
        return row(c.isQuick() ? "★" : String.valueOf(c.no), dotBg, dotFg, c.title, meta, count, c.title, practise, read1);
    }

    /** One list row: numbered dot, title and meta, and an "N questions" pill when {@code count} > 0. */
    private View row(String dotText, int dotBg, int dotFg, String title, String meta, int count, String what,
                     View.OnClickListener onPill, View.OnClickListener onRow) {
        LinearLayout col = UI.col(this);
        col.addView(UI.divider(this, UI.nt(0xFFF1ECE3)));
        LinearLayout r = UI.row(this);
        UI.pad(r, 14, 8, 14, 8);
        r.setMinimumHeight(UI.dp(this, 44));
        r.setBackground(UI.press(this, UI.rr(this, UI.CARD, 0), 0));
        TextView dot = UI.text(this, dotText, 12, dotFg, UI.BOLD);
        dot.setGravity(Gravity.CENTER);
        dot.setBackground(UI.rr(this, dotBg, 11));
        r.addView(dot, new LinearLayout.LayoutParams(UI.dp(this, 22), UI.dp(this, 22)));
        LinearLayout t = UI.col(this);
        t.addView(UI.lines(UI.text(this, title, 15, UI.INK, UI.SEMI), 1.15f));
        t.addView(UI.ellipsize(UI.text(this, meta, 12, UI.MUTED, UI.REG), 1));
        LinearLayout.LayoutParams tl = UI.lpW(1);
        tl.leftMargin = tl.rightMargin = UI.dp(this, 10);
        r.addView(t, tl);
        if (count > 0) {
            TextView mini = UI.text(this, count + " questions", 13, UI.INDIGO, UI.BOLD);
            mini.setBackground(UI.press(this, UI.rr(this, UI.INDIGO_SOFT, 8), 8));
            UI.pad(mini, 10, 5, 10, 5);
            mini.setContentDescription(what + " — " + count + " questions to practise");
            mini.setOnClickListener(onPill);
            r.addView(mini);
        }
        r.setOnClickListener(onRow);
        col.addView(r);
        return col;
    }
}
