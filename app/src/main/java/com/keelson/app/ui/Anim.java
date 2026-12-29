package com.keelson.app.ui;

import android.animation.Animator;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.TextView;

/**
 * The canvas keyframes as Android animators. Every method does nothing (the view just shows its end state) when the
 * system's animator duration scale is 0, which is how people switch animations off.
 */
public final class Anim {
    private Anim() {}

    /** cubic-bezier(.2,.8,.2,1), used by ring and grow. */
    public static final PathInterpolator SOFT = new PathInterpolator(.2f, .8f, .2f, 1f);
    private static final DecelerateInterpolator OUT = new DecelerateInterpolator(1.5f);

    public static boolean on() {
        return ValueAnimator.areAnimatorsEnabled();
    }

    /** shake: translateX -7, 6, -4, 3, 0 over .4s. */
    public static void shake(View v) {
        if (!on()) return;
        float d = v.getResources().getDisplayMetrics().density;
        ObjectAnimator a = ObjectAnimator.ofFloat(v, View.TRANSLATION_X, 0, -7 * d, 6 * d, -4 * d, 3 * d, 0);
        a.setDuration(400);
        a.setInterpolator(OUT);
        a.start();
    }

    /** pop: scale 1 → 1.035 → 1 over .35s. */
    public static void pop(View v) {
        scalePulse(v, 1.035f, 350, 0);
    }

    /** bA/bB: the XP pill swells to 1.18 and back over .4s. */
    public static void bump(View v) {
        scalePulse(v, 1.18f, 400, 0);
    }

    public static void scalePulse(View v, float to, long ms, long delay) {
        if (!on()) return;
        ObjectAnimator a = ObjectAnimator.ofPropertyValuesHolder(v,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, to, 1f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, to, 1f));
        a.setDuration(ms);
        a.setStartDelay(delay);
        a.start();
    }

    /** rise: fade in while moving up from {@code fromDp} (canvas uses 8 or 12px). */
    public static void rise(View v, long delay, long ms, float fromDp) {
        if (!on()) {
            v.setAlpha(1);
            v.setTranslationY(0);
            return;
        }
        v.setAlpha(0);
        v.setTranslationY(fromDp * v.getResources().getDisplayMetrics().density);
        v.animate().alpha(1).translationY(0).setStartDelay(delay).setDuration(ms).setInterpolator(OUT).start();
    }

    /** Practice board rise: 12px, .35s. */
    public static void rise(View v, long delay) {
        rise(v, delay, 350, 12);
    }

    /** up: the "+10" label floats 34px up and fades out over .9s, then hides. */
    public static void floatUp(final View v) {
        float d = v.getResources().getDisplayMetrics().density;
        if (!on()) {
            v.setVisibility(View.GONE);
            return;
        }
        v.setVisibility(View.VISIBLE);
        ObjectAnimator a = ObjectAnimator.ofPropertyValuesHolder(v,
                PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, 6 * d, -34 * d),
                PropertyValuesHolder.ofKeyframe(View.ALPHA,
                        android.animation.Keyframe.ofFloat(0f, 0f),
                        android.animation.Keyframe.ofFloat(.2f, 1f),
                        android.animation.Keyframe.ofFloat(1f, 0f)));
        a.setDuration(900);
        a.setInterpolator(OUT);
        a.addListener(new End() {
            @Override
            public void onAnimationEnd(Animator animation) {
                v.setVisibility(View.GONE);
            }
        });
        a.start();
    }

    /** grow: a bar widens from {@code fromFraction} of its size (pivot left, or bottom when vertical). */
    public static void grow(final View v, final boolean vertical, float fromFraction, long delay, long ms) {
        if (!on()) return;
        v.setPivotX(0);
        v.post(new Runnable() {
            @Override
            public void run() {
                v.setPivotX(0);
                v.setPivotY(v.getHeight());
            }
        });
        ObjectAnimator a = ObjectAnimator.ofFloat(v, vertical ? View.SCALE_Y : View.SCALE_X, fromFraction, 1f);
        a.setDuration(ms);
        a.setStartDelay(delay);
        a.setInterpolator(SOFT);
        a.start();
    }

    /** sheet: slides up from below over .3s. */
    public static void sheetIn(View v) {
        v.setVisibility(View.VISIBLE);
        if (!on()) return;
        v.setTranslationY(v.getResources().getDisplayMetrics().heightPixels);
        v.animate().translationY(0).setStartDelay(0).setDuration(300).setInterpolator(SOFT).start();
    }

    public static void sheetOut(final View v) {
        if (!on()) {
            v.setVisibility(View.GONE);
            return;
        }
        v.animate().translationY(v.getHeight()).setDuration(220).setInterpolator(new LinearInterpolator())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        v.setVisibility(View.GONE);
                        v.setTranslationY(0);
                    }
                }).start();
    }

    public static void fadeIn(View v, long ms) {
        v.setVisibility(View.VISIBLE);
        if (!on()) {
            v.setAlpha(1);
            return;
        }
        v.setAlpha(0);
        v.animate().alpha(1).setStartDelay(0).setDuration(ms).start();
    }

    /** inA/inB: a revision card comes in from 40px right, turned 2°, over .35s. */
    public static void cardIn(View v) {
        if (!on()) return;
        float d = v.getResources().getDisplayMetrics().density;
        v.setAlpha(0);
        v.setTranslationX(40 * d);
        v.setRotation(2);
        v.animate().alpha(1).translationX(0).rotation(0).setStartDelay(0).setDuration(350).setInterpolator(OUT).start();
    }

    /** Revision done badge: scale .6 → 1.08 → 1 with a fade, .45s. */
    public static void popIn(View v) {
        if (!on()) return;
        v.setAlpha(0);
        ObjectAnimator a = ObjectAnimator.ofPropertyValuesHolder(v,
                PropertyValuesHolder.ofFloat(View.SCALE_X, .6f, 1.08f, 1f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, .6f, 1.08f, 1f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 0f, 1f, 1f));
        a.setDuration(450);
        a.start();
    }

    /** Counts a number up in a TextView, as the XP tile does (70ms a step in the canvas, capped at 1.2s). */
    public static void countUp(final TextView t, final String prefix, final int to, final String suffix) {
        if (!on() || to <= 0) {
            t.setText(prefix + to + suffix);
            return;
        }
        ValueAnimator a = ValueAnimator.ofInt(0, to);
        a.setDuration(Math.min(1200, 70L * to));
        a.setInterpolator(new LinearInterpolator());
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator va) {
                t.setText(prefix + va.getAnimatedValue() + suffix);
            }
        });
        a.start();
    }

    /** Plays views' rise one after another, {@code stepMs} apart (Home uses .08s steps). */
    public static void stagger(long stepMs, View... views) {
        for (int i = 0; i < views.length; i++) rise(views[i], i * stepMs, 500, 8);
    }

    public static AnimatorSet together(Animator... a) {
        AnimatorSet s = new AnimatorSet();
        s.playTogether(a);
        return s;
    }

    /** Listener with empty methods, so callers override only what they need. */
    public abstract static class End implements Animator.AnimatorListener {
        @Override public void onAnimationStart(Animator a) {}
        @Override public void onAnimationCancel(Animator a) {}
        @Override public void onAnimationRepeat(Animator a) {}
    }
}
