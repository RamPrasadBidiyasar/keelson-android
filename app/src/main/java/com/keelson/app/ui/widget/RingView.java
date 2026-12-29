package com.keelson.app.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import com.keelson.app.ui.Anim;

/** Progress ring as on Home, Practice and Progress: a track circle and a round-capped arc from 12 o'clock. */
public class RingView extends View {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private float shown, target;
    private ValueAnimator anim;

    public RingView(Context c, int trackColor, int fillColor, float strokeDp) {
        super(c);
        float w = strokeDp * c.getResources().getDisplayMetrics().density;
        for (Paint p : new Paint[]{track, fill}) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(w);
        }
        fill.setStrokeCap(Paint.Cap.ROUND);
        track.setColor(trackColor);
        fill.setColor(fillColor);
    }

    public void setFillColor(int color) {
        fill.setColor(color);
        invalidate();
    }

    /** Sets progress 0..1; with {@code animate} the arc draws from empty over 1.1s (the canvas ring keyframe). */
    public void setProgress(float p, boolean animate) {
        target = Math.max(0, Math.min(1, p));
        if (anim != null) anim.cancel();
        if (!animate || !Anim.on()) {
            shown = target;
            invalidate();
            return;
        }
        anim = ValueAnimator.ofFloat(0, target);
        anim.setDuration(1100);
        anim.setInterpolator(Anim.SOFT);
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                shown = (float) a.getAnimatedValue();
                invalidate();
            }
        });
        anim.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float half = fill.getStrokeWidth() / 2;
        box.set(half, half, getWidth() - half, getHeight() - half);
        canvas.drawOval(box, track);
        if (shown > 0.001f) canvas.drawArc(box, -90, 360 * shown, false, fill);
    }
}
