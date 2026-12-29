package com.keelson.app.ui.screen;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;

import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.keelson.app.data.Bank;
import com.keelson.app.data.BankStore;
import com.keelson.app.data.Question;
import com.keelson.app.data.Subjects;
import com.keelson.app.exam.PracticeSet;
import com.keelson.app.exam.RevisionDeck;
import com.keelson.app.sched.Ladder;
import com.keelson.app.sched.Rating;
import com.keelson.app.store.Progress;
import com.keelson.app.store.Store;
import com.keelson.app.ui.Anim;
import com.keelson.app.ui.BaseActivity;
import com.keelson.app.ui.Guide;
import com.keelson.app.ui.Nav;
import com.keelson.app.ui.RichText;
import com.keelson.app.ui.TabBar;
import com.keelson.app.ui.UI;
import com.keelson.app.ui.widget.TickView;
import java.util.ArrayList;
import java.util.List;

/**
 * Revision (board 9): the due wrong MCQs come first, as the main card, then the flip cards
 * on the 1-3-7-21 ladder.
 */
public class RevisionActivity extends BaseActivity {
    private Bank bank;
    private List<Question> deck = new ArrayList<>();
    private int i, good, rated;
    private boolean flipped, replay;
    private LinearLayout body, stage, rateRow;
    private TextView leftNote, wrongCount, wrongButton;
    private com.keelson.app.ui.widget.BarView deckBar;
    private FrameLayout flip;
    private View front, back;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        bank = BankStore.get(this);
        body = UI.col(this);
        UI.pad(body, 20, 14, 20, 16);
        setScreen(body, TabBar.REVISION, true);

        UI.add(body, UI.text(this, "Revision", 26, UI.INK, UI.BOLD), 0);

        LinearLayout wrong = UI.card(this, 20);
        UI.pad(wrong, 18, 16, 18, 18);
        wrong.addView(UI.text(this, "Past mistakes", 13, UI.MUTED, UI.BOLD));
        wrongCount = UI.text(this, "", 30, UI.INDIGO, UI.BOLD);
        UI.add(wrong, wrongCount, 2);
        UI.add(wrong, UI.lines(UI.text(this, "Questions you got wrong in practice and tests, due today. Answer them right, and they come back after 3, 7 and 21 days.",
                14, UI.INK2, UI.REG), 1.25f), 4);
        wrongButton = UI.button(this, "", UI.INDIGO, UI.CARD);
        wrongButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Nav.practice(RevisionActivity.this, null, null, PracticeSet.Mode.WRONG_ONLY.name(), null, "Past mistakes", false, 50);
            }
        });
        UI.add(wrong, wrongButton, 14);
        UI.add(body, wrong, 14);

        LinearLayout cardsHead = UI.row(this);
        cardsHead.setGravity(Gravity.BOTTOM);
        cardsHead.addView(UI.text(this, "Flashcards", 18, UI.INK, UI.BOLD), UI.lpW(1));
        leftNote = UI.text(this, "", 13, UI.MUTED, UI.REG);
        cardsHead.addView(leftNote);
        UI.add(body, cardsHead, 24);
        Guide.show(this, "revision",
                Guide.step(wrong, "Past mistakes",
                        "Questions you get wrong in practice and tests come here by themselves. Press the button to do them again."),
                Guide.step(cardsHead, "Flashcards",
                        "Today's cards are below: think of the answer first, then turn the card. A card you forgot comes back after 1, 3, 7 and 21 days."));

        deckBar = new com.keelson.app.ui.widget.BarView(this, UI.LINE_SOFT, UI.INDIGO);
        LinearLayout.LayoutParams dbl = new LinearLayout.LayoutParams(-1, UI.dp(this, 4));
        dbl.topMargin = UI.dp(this, 10);
        body.addView(deckBar, dbl);

        stage = UI.col(this);
        UI.add(body, stage, 12);
        UI.add(body, ladder(), 14);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!replay) {
            deck = RevisionDeck.today(bank, progress(), System.currentTimeMillis());
            i = 0;
            good = 0;
            rated = 0;
        }
        refreshCounts();
        showCard();
    }

    private void refreshCounts() {
        int left = Math.max(0, deck.size() - i);
        leftNote.setText("Today " + left + " left");
        int wrongDue = RevisionDeck.wrongMcqsDue(bank, progress(), System.currentTimeMillis());
        wrongCount.setText(wrongDue + " questions");
        wrongButton.setText(wrongDue > 0 ? "Repeat mistakes →" : "No mistakes left today");
        wrongButton.setEnabled(wrongDue > 0);
        wrongButton.setAlpha(wrongDue > 0 ? 1f : .45f);
        if (deckBar != null) deckBar.set(deck.isEmpty() ? 1f : Math.min(1f, i / (float) deck.size()), UI.INDIGO);
    }

    private void showCard() {
        stage.removeAllViews();
        if (i >= deck.size()) {
            showFinished();
            return;
        }
        final Question q = deck.get(i);
        flipped = false;
        flip = new FrameLayout(this);
        flip.setMeasureAllChildren(true); // same height on both sides, so the card does not jump when it turns
        flip.setMinimumHeight(UI.dp(this, 280));
        flip.setCameraDistance(UI.dp(this, 1200) * getResources().getDisplayMetrics().density);
        front = face(q, false);
        back = face(q, true);
        back.setVisibility(View.GONE);
        flip.addView(front, new FrameLayout.LayoutParams(-1, -1));
        flip.addView(back, new FrameLayout.LayoutParams(-1, -1));
        flip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                turn();
            }
        });
        flip.setContentDescription("Show answer");
        stage.addView(flip, UI.matchWrap());
        Anim.cardIn(flip);

        rateRow = UI.row(this);
        TextView hint = UI.lines(UI.text(this, "Think of the answer first, then turn the card", 13, UI.MUTED, UI.REG), 1.2f);
        hint.setGravity(Gravity.CENTER);
        rateRow.addView(hint, new LinearLayout.LayoutParams(-1, UI.dp(this, 58)));
        rateRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rl = UI.matchWrap();
        rl.topMargin = UI.dp(this, 14);
        stage.addView(rateRow, rl);
    }

    private View face(Question q, boolean isBack) {
        LinearLayout f = UI.col(this);
        UI.pad(f, 20, 20, 20, 20);
        String sub = Subjects.label(q.subjectCode) + " · " + q.topic;
        if (!isBack) {
            f.setBackground(UI.outline(this, UI.CARD, 20, UI.LINE, 1));
            LinearLayout top = UI.row(this);
            top.addView(UI.ellipsize(UI.text(this, sub, 12, UI.MUTED, UI.BOLD), 1), UI.lpW(1));
            top.addView(UI.text(this, (i + 1) + " / " + deck.size(), 12, UI.MUTED, UI.BOLD));
            f.addView(top);
            LinearLayout mid = UI.col(this);
            mid.setGravity(Gravity.CENTER_VERTICAL);
            mid.addView(UI.lines(UI.text(this, RichText.inline(q.text), 21, UI.INK, UI.BOLD), 1.3f));
            LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-1, 0, 1);
            ml.topMargin = UI.dp(this, 14);
            ml.bottomMargin = UI.dp(this, 14);
            f.addView(mid, ml);
            TextView tap = UI.text(this, "Tap to see the answer", 14, UI.INDIGO, UI.BOLD);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
            tl.gravity = Gravity.CENTER_HORIZONTAL;
            tl.topMargin = UI.dp(this, 10);
            f.addView(tap, tl);
        } else {
            f.setBackground(UI.rr(this, UI.NAVY, 20));
            f.addView(UI.text(this, "Answer", 12, UI.NAVY_SOFT, UI.BOLD));
            LinearLayout mid = UI.col(this);
            mid.setGravity(Gravity.CENTER_VERTICAL);
            mid.addView(UI.lines(UI.text(this, RichText.inline(q.back), 24, UI.ON_NAVY, UI.BOLD), 1.25f));
            TextView qq = UI.lines(UI.text(this, RichText.inline(q.text), 14, UI.NAVY_SOFT, UI.REG), 1.35f);
            LinearLayout.LayoutParams ql = UI.matchWrap();
            ql.topMargin = UI.dp(this, 10);
            mid.addView(qq, ql);
            f.addView(mid, new LinearLayout.LayoutParams(-1, 0, 1));
            f.addView(UI.ellipsize(UI.lines(UI.text(this, q.explanation, 13, UI.NAVY_SOFT, UI.REG), 1.3f), 4));
        }
        return f;
    }

    /** Flips the card over .5s (rotateY 180 split in two halves), then shows the rating buttons. */
    private void turn() {
        final boolean toBack = !flipped;
        flipped = toBack;
        if (!Anim.on()) {
            front.setVisibility(toBack ? View.GONE : View.VISIBLE);
            back.setVisibility(toBack ? View.VISIBLE : View.GONE);
        } else {
            flip.animate().rotationY(toBack ? 90 : -90).setDuration(250).setInterpolator(new android.view.animation.AccelerateInterpolator())
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            front.setVisibility(toBack ? View.GONE : View.VISIBLE);
                            back.setVisibility(toBack ? View.VISIBLE : View.GONE);
                            flip.setRotationY(toBack ? -90 : 90);
                            flip.animate().rotationY(0).setDuration(250).setInterpolator(Anim.SOFT).withEndAction(null).start();
                        }
                    }).start();
        }
        if (toBack && rateRow.getChildCount() == 1) showRatings();
    }

    private void showRatings() {
        rateRow.removeAllViews();
        Ladder.Card c = progress().revision.get(deck.get(i).id);
        int g = Ladder.gapDays(c, Rating.GOOD);
        rateRow.addView(rate("Forgot", "tomorrow", UI.dk(0xFFE3B3A4), UI.WRONG_INK, Rating.AGAIN), UI.lpW(1));
        rateRow.addView(rate("Hard", Ladder.HARD_DAYS + " days later", UI.dk(0xFFEBC78E), UI.dk(0xFF8A4A06), Rating.HARD), gapLp());
        rateRow.addView(rate("Knew it", g == 0 ? "known" : g + " days later", UI.dk(0xFF9ECDB2), UI.CORRECT_INK, Rating.GOOD), gapLp());
        Anim.rise(rateRow, 0);
    }

    private LinearLayout.LayoutParams gapLp() {
        LinearLayout.LayoutParams lp = UI.lpW(1);
        lp.leftMargin = UI.dp(this, 8);
        return lp;
    }

    private View rate(String label, String sub, int border, int color, final Rating r) {
        LinearLayout b = UI.col(this);
        b.setGravity(Gravity.CENTER);
        b.setBackground(UI.press(this, UI.outline(this, UI.CARD, 14, border, 1.5f), 14));
        b.setMinimumHeight(UI.dp(this, 62));
        UI.pad(b, 4, 8, 4, 8);
        TextView l = UI.text(this, label, 14, color, UI.BOLD);
        l.setGravity(Gravity.CENTER);
        l.setSingleLine(true);
        b.addView(l, new LinearLayout.LayoutParams(-2, -2));
        TextView sb = UI.text(this, sub, 12, UI.MUTED, UI.SEMI);
        sb.setGravity(Gravity.CENTER);
        b.addView(sb, new LinearLayout.LayoutParams(-2, -2));
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                rateCard(r);
            }
        });
        return b;
    }

    private void rateCard(Rating r) {
        Question q = deck.get(i);
        if (!replay) {
            Progress p = progress();
            p.rate(q.id, r, System.currentTimeMillis());
            Store.save(this);
        }
        rated++;
        if (r == Rating.GOOD) good++;
        i++;
        refreshCounts();
        showCard();
    }

    private void showFinished() {
        LinearLayout done = UI.col(this);
        done.setGravity(Gravity.CENTER);
        done.setBackground(UI.outline(this, UI.CARD, 20, UI.LINE, 1));
        UI.pad(done, 20, 20, 20, 20);
        FrameLayout badge = new FrameLayout(this);
        badge.setBackground(UI.rr(this, UI.CORRECT_BG, 36));
        TickView tick = new TickView(this, UI.CORRECT);
        badge.addView(tick, new FrameLayout.LayoutParams(UI.dp(this, 34), UI.dp(this, 34), Gravity.CENTER));
        done.addView(badge, new LinearLayout.LayoutParams(UI.dp(this, 72), UI.dp(this, 72)));
        Anim.popIn(badge);
        tick.play();
        boolean none = deck.isEmpty();
        TextView title = UI.text(this, none ? "No cards today" : "Today's cards are done", 22, UI.INK, UI.BOLD);
        title.setGravity(Gravity.CENTER);
        UI.add(done, title, 10);
        int wrongDue = RevisionDeck.wrongMcqsDue(bank, progress(), System.currentTimeMillis());
        String wrongLine = wrongDue > 0 ? " left · " + wrongDue + " wrong questions are waiting in practice." : "";
        String summary = none
                ? "New cards come tomorrow." + wrongLine
                : good + " cards known, " + (rated - good) + " will be back soon." + wrongLine;
        TextView s = UI.lines(UI.text(this, summary, 14, UI.INK2, UI.REG), 1.3f);
        s.setGravity(Gravity.CENTER);
        UI.add(done, s, 10);
        final List<Question> more = RevisionDeck.extraNew(bank, progress(), 10);
        if (!more.isEmpty()) {
            TextView moreBtn = UI.button(this, more.size() + " more new cards", UI.INDIGO, UI.CARD);
            UI.pad(moreBtn, 18, 0, 18, 0);
            moreBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    replay = false;
                    deck = more;
                    i = 0;
                    good = 0;
                    rated = 0;
                    refreshCounts();
                    showCard();
                }
            });
            LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-2, UI.dp(this, 46));
            ml.topMargin = UI.dp(this, 16);
            done.addView(moreBtn, ml);
        }
        if (!none) {
            TextView again = UI.text(this, "Show again", 15, UI.INK, UI.BOLD);
            again.setGravity(Gravity.CENTER);
            again.setMinHeight(UI.dp(this, 44));
            again.setBackground(UI.press(this, UI.outline(this, UI.CARD, 12, UI.BTN_LINE, 1.5f), 12));
            UI.pad(again, 16, 0, 16, 0);
            again.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    replay = true;
                    i = 0;
                    good = 0;
                    rated = 0;
                    refreshCounts();
                    showCard();
                }
            });
            LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-2, -2);
            al.topMargin = UI.dp(this, more.isEmpty() ? 16 : 10);
            done.addView(again, al);
        }
        stage.addView(done, new LinearLayout.LayoutParams(-1, UI.dp(this, 402)));
    }

    private View ladder() {
        LinearLayout box = UI.card(this, 14);
        UI.pad(box, 12, 10, 12, 10);
        box.addView(UI.text(this, "When a mistake comes back", 12, UI.MUTED, UI.BOLD));
        LinearLayout r = UI.row(this);
        String[] steps = {"1 day", "3", "7", "21"};
        int[][] colors = {{UI.WRONG_BG, UI.WRONG_INK}, {UI.SAFFRON_BG, UI.dk(0xFF8A4A06)}, {UI.INDIGO_SOFT, UI.INDIGO}, {UI.CORRECT_BG, UI.CORRECT_INK}};
        for (int k = 0; k < steps.length; k++) {
            r.addView(UI.tag(this, steps[k], colors[k][0], colors[k][1]));
            r.addView(arrow());
        }
        r.addView(UI.text(this, "known", 13, UI.CORRECT_INK, UI.BOLD));
        LinearLayout.LayoutParams lp = UI.matchWrap();
        lp.topMargin = UI.dp(this, 6);
        box.addView(r, lp);
        return box;
    }

    private View arrow() {
        TextView a = UI.text(this, "→", 13, UI.nt(0xFFB0A898), UI.BOLD);
        UI.pad(a, 4, 0, 4, 0);
        return a;
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (i >= deck.size()) replay = false;
    }

}
