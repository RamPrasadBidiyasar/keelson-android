package com.keelson.app.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.Typeface;
import android.view.animation.DecelerateInterpolator;
import com.keelson.app.ui.Anim;
import com.keelson.app.ui.UI;

/** Mock-by-mock marks as on the MockAnalysis board: baseline, indigo line that draws in, dots, values and labels. */
public class LineChartView extends android.view.View {
    private float[] values = new float[0];
    private String[] labels = new String[0], valueLabels = new String[0];
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG), base = new Paint(Paint.ANTI_ALIAS_FLAG),
            dot = new Paint(Paint.ANTI_ALIAS_FLAG), ring = new Paint(Paint.ANTI_ALIAS_FLAG),
            text = new Paint(Paint.ANTI_ALIAS_FLAG), bold = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path(), part = new Path();
    private final PathMeasure measure = new PathMeasure();
    private float drawn = 1f;
    private final float d;

    public LineChartView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(2.5f * d);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setColor(UI.INDIGO);
        base.setColor(UI.LINE_SOFT);
        base.setStrokeWidth(d);
        dot.setColor(UI.INDIGO);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(3 * d);
        ring.setColor(UI.INDIGO);
        text.setTextSize(11 * getResources().getDisplayMetrics().scaledDensity);
        text.setColor(UI.MUTED);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(UI.REG);
        bold.set(text);
        bold.setColor(UI.INK);
        bold.setTypeface(Typeface.create(UI.BOLD, Typeface.BOLD));
    }

    public void setData(float[] values, String[] labels, String[] valueLabels) {
        this.values = values;
        this.labels = labels;
        this.valueLabels = valueLabels;
        setContentDescription(describe());
        if (Anim.on() && values.length > 1) {
            ValueAnimator a = ValueAnimator.ofFloat(0, 1);
            a.setDuration(1200);
            a.setStartDelay(200);
            a.setInterpolator(new DecelerateInterpolator());
            a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator v) {
                    drawn = (float) v.getAnimatedValue();
                    invalidate();
                }
            });
            drawn = 0;
            a.start();
        } else {
            drawn = 1;
            invalidate();
        }
    }

    private String describe() {
        StringBuilder b = new StringBuilder("Marks:");
        for (int i = 0; i < values.length; i++) b.append(i == 0 ? " " : ", ").append(labels[i]).append(' ').append(valueLabels[i]);
        return b.toString();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float baseY = h - 16 * d, top = 20 * d, padX = 30 * d;
        c.drawLine(0, baseY, w, baseY, base);
        int n = values.length;
        if (n == 0) return;
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (float v : values) {
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        float span = Math.max(20, max - min);
        float lo = min - span * .6f, hi = max + span * .15f;
        float[] xs = new float[n], ys = new float[n];
        for (int i = 0; i < n; i++) {
            xs[i] = n == 1 ? w / 2 : padX + i * (w - 2 * padX) / (n - 1);
            ys[i] = baseY - 4 * d - (values[i] - lo) / (hi - lo) * (baseY - 4 * d - top);
        }
        path.reset();
        for (int i = 0; i < n; i++) {
            if (i == 0) path.moveTo(xs[i], ys[i]);
            else path.lineTo(xs[i], ys[i]);
        }
        measure.setPath(path, false);
        part.reset();
        measure.getSegment(0, measure.getLength() * drawn, part, true);
        c.drawPath(part, line);
        for (int i = 0; i < n; i++) {
            boolean last = i == n - 1;
            if (last) {
                dot.setColor(UI.CARD);
                c.drawCircle(xs[i], ys[i], 5.5f * d, dot);
                c.drawCircle(xs[i], ys[i], 5.5f * d, ring);
                dot.setColor(UI.INDIGO);
            } else {
                c.drawCircle(xs[i], ys[i], 4 * d, dot);
            }
            Paint p = last ? bold : text;
            int old = p.getColor();
            if (!last) p.setColor(UI.INK2);
            c.drawText(valueLabels[i], xs[i], ys[i] - 9 * d, p);
            p.setColor(last ? UI.INK : UI.MUTED);
            c.drawText(labels[i], xs[i], h - 2 * d, p);
            p.setColor(old);
        }
    }
}
