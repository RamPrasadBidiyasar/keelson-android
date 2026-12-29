package com.keelson.app.ui.widget;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.keelson.app.R;
import com.keelson.app.ui.Anim;
import com.keelson.app.ui.UI;

/** One answer option (.opt on the Practice board): letter circle and content (text or picture), with right / wrong / dim states. */
public class OptionRow extends LinearLayout {
    public static final int NORMAL = 0, RIGHT = 1, WRONG = 2, DIM = 3, SELECTED = 4;
    private final FrameLayout circle;
    private final TextView letter;
    private final TickView tick;
    private final ImageView cross;

    public OptionRow(Context c, String letterText, View content) {
        super(c);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setMinimumHeight(UI.dp(c, 44));
        UI.pad(this, 13, 11, 13, 11);
        circle = new FrameLayout(c);
        letter = UI.text(c, letterText, 13, UI.INK, UI.BOLD);
        letter.setGravity(Gravity.CENTER);
        circle.addView(letter, new FrameLayout.LayoutParams(-1, -1));
        tick = new TickView(c, UI.CARD);
        circle.addView(tick, new FrameLayout.LayoutParams(UI.dp(c, 16), UI.dp(c, 16), Gravity.CENTER));
        cross = new ImageView(c);
        cross.setImageResource(R.drawable.ic_cross_bold);
        cross.setColorFilter(UI.CARD);
        circle.addView(cross, new FrameLayout.LayoutParams(UI.dp(c, 14), UI.dp(c, 14), Gravity.CENTER));
        addView(circle, new LayoutParams(UI.dp(c, 28), UI.dp(c, 28)));
        LayoutParams lp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1);
        lp.leftMargin = UI.dp(c, 12);
        addView(content, lp);
        setState(NORMAL, false);
    }

    public void setState(int state, boolean animate) {
        Context c = getContext();
        int bg = UI.CARD, border = UI.LINE_OPT;
        if (state == RIGHT) {
            bg = UI.CORRECT_BG;
            border = UI.CORRECT;
        } else if (state == WRONG) {
            bg = UI.WRONG_BG;
            border = UI.WRONG;
        } else if (state == SELECTED) {
            bg = UI.INDIGO_BG;
            border = UI.INDIGO;
        }
        setBackground(UI.press(c, UI.outline(c, bg, 14, border, 1.5f), 14));
        boolean filled = state == RIGHT || state == WRONG;
        circle.setBackground(filled ? UI.rr(c, state == RIGHT ? UI.CORRECT : UI.WRONG, 14)
                : state == SELECTED ? UI.rr(c, UI.INDIGO, 14) : UI.outline(c, 0, 14, UI.nt(0xFFCFC7B8), 1.5f));
        letter.setVisibility(filled ? GONE : VISIBLE);
        letter.setTextColor(state == SELECTED ? UI.CARD : UI.INK);
        tick.setVisibility(state == RIGHT ? VISIBLE : GONE);
        cross.setVisibility(state == WRONG ? VISIBLE : GONE);
        setAlpha(state == DIM ? .55f : 1f);
        if (!animate) return;
        if (state == RIGHT) {
            tick.play();
            Anim.pop(this);
        } else if (state == WRONG) {
            Anim.shake(this);
        }
    }
}
