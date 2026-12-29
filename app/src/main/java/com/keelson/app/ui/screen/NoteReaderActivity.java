package com.keelson.app.ui.screen;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.webkit.WebView;
import android.widget.LinearLayout;
import com.keelson.app.data.Bank;
import com.keelson.app.data.BankStore;
import com.keelson.app.data.NotesIndex;
import com.keelson.app.data.Question;
import com.keelson.app.data.Subjects;
import com.keelson.app.exam.PracticeSet;
import com.keelson.app.store.Progress;
import com.keelson.app.ui.BaseActivity;
import com.keelson.app.ui.Nav;
import com.keelson.app.ui.NotesWeb;
import com.keelson.app.ui.UI;
import com.keelson.app.ui.widget.BarView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Reads one notes chapter: the chapter's section of the notes book HTML in the {@link NotesWeb} frame, with the PDFs'
 * own stylesheet, colour theme and Noto Devanagari fonts (assets/notes, built by tools/pack_notes.py), so it looks like
 * the PDF but reflows to the phone. Saves how far the chapter has been read (for the list's dots) and the scroll position (to
 * resume). Ends with "practise this chapter" and "next chapter". Extra: key ("dbms/06").
 */
public class NoteReaderActivity extends BaseActivity {
    /** Words from the notes search, which are marked and scrolled to when the chapter opens. */
    static final String EXTRA_FIND = "find";
    private static final String PRACTICE = "keelson://practice", NEXT = "keelson://next", LIST = "keelson://list";

    private NotesIndex.Chapter chapter;
    private NotesIndex.Chapter next;
    private WebView web;
    private BarView readBar;
    private boolean restored;
    private float resumeAt;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        NotesIndex index = NotesIndex.get(this);
        chapter = index.byKey(getIntent().getStringExtra("key"));
        if (chapter == null) {
            finish();
            return;
        }
        next = index.next(chapter);

        LinearLayout root = UI.col(this);
        root.setBackgroundColor(UI.CARD);
        root.addView(NotesWeb.topBar(this, progress(), Subjects.label(chapter.subject), chapterLabel(chapter), new NotesWeb.SizeChange() {
            @Override
            public void changed(int zoom) {
                final float at = position();
                web.getSettings().setTextZoom(zoom);
                web.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        if (web != null) scrollToFraction(at);
                    }
                }, 120);
            }
        }));
        readBar = new BarView(this, UI.LINE_SOFT, UI.INDIGO);
        root.addView(readBar, new LinearLayout.LayoutParams(-1, UI.dp(this, 3)));

        web = NotesWeb.create(this, new NotesWeb.Links() {
            @Override
            public void open(String url) {
                NoteReaderActivity.this.open(url);
            }

            @Override
            public void loaded() {
                web.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        if (web == null) return;
                        String wanted = getIntent().getStringExtra(EXTRA_FIND);
                        if (wanted == null) {
                            scrollToFraction(resumeAt);
                        } else {
                            web.findAllAsync(wanted);
                        }
                        restored = true;
                        saveProgress();
                        if (com.keelson.app.ui.Anim.on() && web.getAlpha() < 1f) web.animate().alpha(1f).setDuration(180).start();
                        else web.setAlpha(1f);
                    }
                }, 150);
            }
        });
        if (com.keelson.app.ui.Anim.on()) web.setAlpha(0f);
        web.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            @Override
            public void onScrollChange(View v, int x, int y, int ox, int oy) {
                if (restored) saveProgress();
            }
        });
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        setScreen(root, -1, false);
        getWindow().setStatusBarColor(UI.CARD);

        Progress p = progress();
        resumeAt = state != null ? state.getFloat("at", 0) : chapter.key.equals(p.lastNote) ? p.lastNoteAt : 0;
        NotesWeb.load(web, p.noteSize, chapter.subject, page());
    }

    static String chapterLabel(NotesIndex.Chapter c) {
        return c.isQuick() ? c.title : "Chapter " + c.no + " · " + c.title;
    }

    /** The chapter's section, then the end-of-chapter links. */
    private String page() {
        String section = read(chapter.asset());
        StringBuilder b = new StringBuilder(section == null ? 1024 : section.length() + 2048);
        b.append(section != null ? section : "<p class=\"missing\">This chapter could not be opened.</p>");
        b.append("<div class=\"end\">");
        int n = practiceCount();
        if (n > 0) link(b, PRACTICE, "go", "Practise the " + n + " questions of this chapter");
        if (next != null) link(b, NEXT, "", "Next: " + chapterLabel(next) + " →");
        else link(b, LIST, "", "All chapters");
        b.append("</div>");
        return b.toString();
    }

    private static void link(StringBuilder b, String href, String cls, String label) {
        b.append("<a href=\"").append(href).append("\" class=\"").append(cls).append("\">").append(TextUtils.htmlEncode(label)).append("</a>");
    }

    private int practiceCount() {
        if (chapter.topics.isEmpty()) return 0;
        Bank bank = BankStore.get(this);
        List<Question> pool = bank.byTopics(chapter.subject, chapter.topics);
        return PracticeSet.available(pool, progress()).size();
    }

    /** The end-of-chapter links; anything else is ignored (notes are offline and have no outside links). */
    private void open(String url) {
        if (PRACTICE.equals(url)) {
            if (chapter.topics.size() == 1) {
                Nav.practice(this, chapter.subject, chapter.topics.get(0), null, null, null);
            } else {
                Nav.practiceTopics(this, chapter.subject, chapter.topics.toArray(new String[0]), chapter.title);
            }
        } else if (NEXT.equals(url) && next != null) {
            Intent i = Nav.intent(this, "NoteReaderActivity");
            i.putExtra("key", next.key);
            startActivity(i);
            finish();
            overridePendingTransition(0, 0);
        } else if (LIST.equals(url)) {
            finish();
        }
    }

    private String read(String asset) {
        try (InputStream in = getAssets().open(asset)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    /** Height of the laid-out page in screen pixels. */
    private int contentPx() {
        return Math.round(web.getContentHeight() * getResources().getDisplayMetrics().density);
    }

    /** Scroll position as 0–1 of the scrollable range. */
    private float position() {
        int range = contentPx() - web.getHeight();
        return range <= 0 ? 0 : Math.max(0, Math.min(1, web.getScrollY() / (float) range));
    }

    private void scrollToFraction(float at) {
        int range = contentPx() - web.getHeight();
        if (range > 0) web.scrollTo(0, Math.round(at * range));
    }

    private void saveProgress() {
        int h = contentPx();
        if (h <= 0) return;
        float seen = Math.min(1f, (web.getScrollY() + web.getHeight()) / (float) h);
        int pct = Math.round(seen * 100);
        Progress p = progress();
        Integer before = p.noteRead.get(chapter.key);
        if (before == null || pct > before) p.noteRead.put(chapter.key, pct);
        p.lastNote = chapter.key;
        p.lastNoteAt = position();
        p.lastWasNote = true;
        Integer best = p.noteRead.get(chapter.key);
        readBar.set(best == null ? 0 : best / 100f, UI.INDIGO);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (web != null) out.putFloat("at", position());
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
