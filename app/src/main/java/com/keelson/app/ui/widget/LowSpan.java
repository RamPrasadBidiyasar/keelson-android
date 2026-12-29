package com.keelson.app.ui.widget;

import android.text.TextPaint;
import android.text.style.MetricAffectingSpan;

/**
 * Draws its text as a subscript. Android's own subscript moves down by half of the font's ascent, which is too far for
 * Mukta's tall ascent: the text ran into the next line. {@link HText} gives lines with this span more room below.
 */
public final class LowSpan extends MetricAffectingSpan {
    /** Extra room below a line with a subscript, as a share of the text size. */
    static final float EXTRA_BELOW = .16f;
    private static final float SIZE = .78f;
    private static final float DROP = .2f;

    @Override
    public void updateDrawState(final TextPaint paint) {
        lower(paint);
    }

    @Override
    public void updateMeasureState(final TextPaint paint) {
        lower(paint);
    }

    private static void lower(final TextPaint paint) {
        paint.baselineShift += Math.round(paint.getTextSize() * DROP);
        paint.setTextSize(paint.getTextSize() * SIZE);
    }
}
