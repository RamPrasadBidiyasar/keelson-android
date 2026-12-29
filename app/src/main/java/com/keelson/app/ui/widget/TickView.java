package com.keelson.app.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import com.keelson.app.ui.Anim;

/** The white tick in a right answer's letter circle; {@link #play} draws it in over .3s after .1s (canvas "draw"). */
public class TickView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path full = new Path(), part = new Path();
    private final PathMeasure measure = new PathMeasure();
    private float progress = 1f;

    public TickView(Context c, int color) {
        super(c);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(color);
    }

    public void play() {
        if (!Anim.on()) {
            progress = 1;
            invalidate();
            return;
        }
        progress = 0;
        ValueAnimator a = ValueAnimator.ofFloat(0, 1);
        a.setDuration(300);
        a.setStartDelay(100);
        a.setInterpolator(new DecelerateInterpolator());
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator v) {
                progress = (float) v.getAnimatedValue();
                invalidate();
            }
        });
        a.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float s = Math.min(getWidth(), getHeight()) / 24f;
        paint.setStrokeWidth(3 * s);
        full.reset();
        full.moveTo(5 * s, 12.5f * s);
        full.lineTo(10 * s, 17 * s);
        full.lineTo(19 * s, 7 * s);
        measure.setPath(full, false);
        part.reset();
        measure.getSegment(0, measure.getLength() * progress, part, true);
        canvas.drawPath(part, paint);
    }
}
