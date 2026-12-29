package com.keelson.app.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** A rounded track with a rounded fill, e.g. subject coverage. Animate it with Anim.grow on the fill. */
public class BarView extends View {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float fraction, reveal = 1f;

    public BarView(Context c, int trackColor, int fillColor) {
        super(c);
        track.setColor(trackColor);
        fill.setColor(fillColor);
    }

    public void set(float fraction, int fillColor) {
        this.fraction = Math.max(0, Math.min(1, fraction));
        fill.setColor(fillColor);
        invalidate();
    }

    /** 0..1 of the fill that is drawn; used for the grow animation. */
    public void setReveal(float v) {
        reveal = v;
        invalidate();
    }

    public float getReveal() {
        return reveal;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float h = getHeight(), rad = h / 2;
        r.set(0, 0, getWidth(), h);
        canvas.drawRoundRect(r, rad, rad, track);
        float w = getWidth() * fraction * reveal;
        if (w > 0) {
            r.set(0, 0, Math.max(w, Math.min(h, getWidth() * fraction)), h);
            canvas.drawRoundRect(r, rad, rad, fill);
        }
    }

    /** grow: fill widens from {@code from} of its length, cubic-bezier(.2,.8,.2,1). */
    public void grow(float from, long delay, long ms) {
        if (!com.keelson.app.ui.Anim.on()) return;
        android.animation.ObjectAnimator a = android.animation.ObjectAnimator.ofFloat(this, "reveal", from, 1f);
        a.setDuration(ms);
        a.setStartDelay(delay);
        a.setInterpolator(com.keelson.app.ui.Anim.SOFT);
        a.start();
    }
}
