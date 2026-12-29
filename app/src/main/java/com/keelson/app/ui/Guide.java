package com.keelson.app.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.keelson.app.store.Store;
import java.util.ArrayList;
import java.util.List;

/**
 * A short first-visit walkthrough for one screen: the screen dims, one control at a time is lit up, and a bubble
 * with an arrow points at it and says what it does.
 *
 * <p>Each screen's guide shows once, the first time that screen is opened (never at install). "Next" moves to the
 * next control, "Got it" or "Skip" ends it, and the back button closes it. The screen's name then goes into
 * {@code Progress.guidesSeen}; Settings can clear that set to show every guide again.
 */
public final class Guide {
    /** Time for the screen to lay out and finish its entry animations before the first control is measured. */
    private static final long START_DELAY_MS = 550;
    private static final String TAG = "keelson-guide";

    private Guide() {}

    /** One lit-up control and what the bubble says about it. */
    public static final class Step {
        final View target;
        final String title;
        final String body;

        Step(View target, String title, String body) {
            this.target = target;
            this.title = title;
            this.body = body;
        }
    }

    /**
     * Describes one control of a guide.
     *
     * @param target The control to light up; a step whose control is hidden or missing is left out.
     * @param title  Bold first line of the bubble.
     * @param body   One or two short sentences.
     * @return The step, to pass to {@link #show}.
     */
    public static Step step(View target, String title, String body) {
        return new Step(target, title, body);
    }

    /**
     * Starts the guide named {@code name} on {@code a}, unless it was finished before or is already on screen.
     *
     * <p>Screens that rebuild themselves on every resume may call this each time; it does nothing once seen.
     *
     * @param a     The screen.
     * @param name  The guide's saved name, one per screen (for example {@code "subjects"}).
     * @param steps The controls in the order they are shown.
     */
    public static void show(final Activity a, final String name, final Step... steps) {
        final ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
        if (Store.get(a).guidesSeen.contains(name) || decor.findViewWithTag(TAG) != null) return;
        decor.postDelayed(new Runnable() {
            @Override
            public void run() {
                List<Step> shown = new ArrayList<>();
                for (Step s : steps) if (s.target != null && s.target.isShown() && s.target.getWidth() > 0) shown.add(s);
                if (a.isFinishing() || shown.isEmpty() || decor.findViewWithTag(TAG) != null) return;
                final Overlay o = new Overlay(a, name, shown);
                o.setTag(TAG);
                decor.addView(o, new FrameLayout.LayoutParams(-1, -1));
                o.post(new Runnable() {
                    @Override
                    public void run() {
                        o.showStep(0);
                    }
                });
            }
        }, START_DELAY_MS);
    }

    /**
     * Closes the guide on {@code a} if one is showing, saving it as seen.
     *
     * @param a The screen whose back button was pressed.
     * @return {@code true} when a guide was closed, so the back press should go no further.
     */
    public static boolean dismiss(Activity a) {
        View o = a.getWindow().getDecorView().findViewWithTag(TAG);
        if (!(o instanceof Overlay)) return false;
        ((Overlay) o).finish();
        return true;
    }

    /**
     * Shows every screen's guide again on its next visit (Settings, Show all guides again).
     *
     * @param c Any context; the change is saved at once.
     */
    public static void showAllAgain(Context c) {
        Store.get(c).guidesSeen.clear();
        Store.save(c);
    }

    /** The dimmed layer with a lit hole over the current control and the bubble beside it. */
    private static final class Overlay extends FrameLayout {
        private final String name;
        private final List<Step> steps;
        private final Paint dim = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arrow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF hole = new RectF();
        private final Path shade = new Path();
        private final Path tip = new Path();
        private LinearLayout bubble;
        private int index;
        private boolean scrolledFor = false;

        Overlay(Context c, String name, List<Step> steps) {
            super(c);
            this.name = name;
            this.steps = steps;
            setWillNotDraw(false);
            dim.setColor(0xB3000000);
            shade.setFillType(Path.FillType.EVEN_ODD);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(UI.dp(c, 2));
            ring.setColor(0xE6FFFFFF);
            arrow.setColor(UI.CARD);
            setClickable(true);
            setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    next();
                }
            });
            setAlpha(0f);
            animate().alpha(1f).setDuration(Anim.on() ? 220 : 0).start();
        }

        /**
         * Lights up step {@code i}'s control and places the bubble; a control off screen is scrolled into view first.
         * A very tall control (a long list card) is lit only at its top, so the bubble keeps room on screen.
         */
        void showStep(int i) {
            index = i;
            final Step s = steps.get(i);
            int[] at = new int[2];
            int[] me = new int[2];
            s.target.getLocationInWindow(at);
            getLocationInWindow(me);
            float pad = UI.dp(getContext(), 6);
            hole.set(at[0] - me[0] - pad, at[1] - me[1] - pad, at[0] - me[0] + s.target.getWidth() + pad, at[1] - me[1] + s.target.getHeight() + pad);
            if (!scrolledFor && bringIntoView(s.target)) {
                scrolledFor = true;
                post(new Runnable() {
                    @Override
                    public void run() {
                        showStep(index);
                    }
                });
                return;
            }
            scrolledFor = false;
            hole.bottom = Math.min(hole.bottom, hole.top + Math.max(UI.dp(getContext(), 200), getHeight() * .3f));
            placeBubble(s);
            invalidate();
        }

        /** Scrolls the control's ScrollView so the control sits in the upper third; false when nothing moved. */
        private boolean bringIntoView(View target) {
            int margin = UI.dp(getContext(), 96);
            if (hole.top >= margin && hole.bottom <= getHeight() - margin * 2) return false;
            for (ViewParent p = target.getParent(); p instanceof View; p = p.getParent()) {
                if (p instanceof ScrollView) {
                    ScrollView sv = (ScrollView) p;
                    int before = sv.getScrollY();
                    sv.scrollBy(0, (int) (hole.top - getHeight() / 4f));
                    return sv.getScrollY() != before;
                }
            }
            return false;
        }

        private void placeBubble(Step s) {
            if (bubble != null) removeView(bubble);
            bubble = card(s);
            int side = UI.dp(getContext(), 20);
            int gap = UI.dp(getContext(), 14);
            int width = getWidth() - 2 * side;
            bubble.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(getHeight(), MeasureSpec.AT_MOST));
            int h = bubble.getMeasuredHeight();
            boolean below = getHeight() - hole.bottom >= h + gap * 2 || hole.top < h + gap * 2;
            int top = below ? (int) hole.bottom + gap : (int) hole.top - gap - h;
            LayoutParams lp = new LayoutParams(width, LayoutParams.WRAP_CONTENT);
            lp.leftMargin = side;
            lp.topMargin = Math.max(gap, Math.min(top, getHeight() - h - gap));
            addView(bubble, lp);
            float x = Math.max(side + gap * 2, Math.min(hole.centerX(), getWidth() - side - gap * 2));
            float edge = below ? lp.topMargin : lp.topMargin + h;
            float toward = below ? -gap + UI.dp(getContext(), 2) : gap - UI.dp(getContext(), 2);
            tip.reset();
            tip.moveTo(x - gap * .8f, edge + (below ? 1 : -1));
            tip.lineTo(x, edge + toward);
            tip.lineTo(x + gap * .8f, edge + (below ? 1 : -1));
            tip.close();
            bubble.setAlpha(0f);
            bubble.animate().alpha(1f).setDuration(Anim.on() ? 180 : 0).start();
        }

        /** The bubble: title and step count, the text, then "Skip" and "Next" / "Got it". */
        private LinearLayout card(Step s) {
            Context c = getContext();
            LinearLayout box = UI.col(c);
            box.setBackground(UI.rr(c, UI.CARD, 16));
            box.setElevation(UI.dp(c, 6));
            UI.pad(box, 16, 14, 16, 10);
            box.setClickable(true);
            LinearLayout head = UI.row(c);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.addView(UI.text(c, s.title, 16, UI.INK, UI.BOLD), UI.lpW(1));
            if (steps.size() > 1) head.addView(UI.text(c, (index + 1) + " / " + steps.size(), 12, UI.MUTED, UI.REG));
            box.addView(head);
            UI.add(box, UI.lines(UI.text(c, s.body, 14, UI.INK2, UI.REG), 1.3f), 6);
            LinearLayout actions = UI.row(c);
            actions.setGravity(Gravity.CENTER_VERTICAL);
            boolean last = index == steps.size() - 1;
            if (!last) actions.addView(action(UI.text(c, "Skip", 14, UI.MUTED, UI.SEMI), false));
            actions.addView(new View(c), new LinearLayout.LayoutParams(0, 0, 1));
            actions.addView(action(UI.pill(c, last ? "Got it" : "Next", 14, UI.INDIGO, UI.CARD), true));
            UI.add(box, actions, 10);
            return box;
        }

        private View action(TextView t, final boolean forward) {
            if (!forward) UI.pad(t, 4, 8, 12, 8);
            t.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (forward) next(); else finish();
                }
            });
            return t;
        }

        private void next() {
            if (index + 1 < steps.size()) showStep(index + 1); else finish();
        }

        /** Saves the guide as seen and fades the layer out. */
        void finish() {
            Store.get(getContext()).guidesSeen.add(name);
            Store.save(getContext());
            setClickable(false);
            animate().alpha(0f).setDuration(Anim.on() ? 180 : 0).withEndAction(new Runnable() {
                @Override
                public void run() {
                    if (getParent() != null) ((ViewGroup) getParent()).removeView(Overlay.this);
                }
            }).start();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float r = UI.dp(getContext(), 14);
            shade.reset();
            shade.addRect(0, 0, getWidth(), getHeight(), Path.Direction.CW);
            shade.addRoundRect(hole, r, r, Path.Direction.CW);
            canvas.drawPath(shade, dim);
            canvas.drawRoundRect(hole, r, r, ring);
        }

        @Override
        protected void dispatchDraw(Canvas canvas) {
            super.dispatchDraw(canvas);
            if (bubble != null) {
                canvas.drawPath(tip, arrow);
            }
        }
    }
}
