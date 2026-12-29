package com.keelson.app.ui.widget;

import android.content.Context;
import android.graphics.Paint;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.LineHeightSpan;
import android.widget.TextView;

/**
 * A TextView whose lines can be an exact multiple of the text size, as CSS line-height is.
 * <p>
 * Mukta's own line box is 1.66× the size, and {@code setLineSpacing(0, m)} multiplies that, so the canvas's
 * "line-height: 1.3" came out at 2.16×. Here a span sets every line (first and last included) to {@code mult × size},
 * never below {@link #MIN} so Devanagari top matras (to 0.95 em) and lower matras (to 0.32 em) are never clipped.
 */
public class HText extends TextView {
    /** Smallest line box that still holds every Devanagari mark Mukta draws. */
    public static final float MIN = 1.3f;
    /** Share of the line box above the baseline: Mukta's marks reach 0.95 em up and 0.32 em down. */
    private static final float ABOVE = 0.95f / 1.27f;

    private float mult;

    public HText(Context c) {
        super(c);
    }

    /** Sets lines to {@code m × text size} (at least {@link #MIN}); 0 restores the font's own spacing. */
    public void setLineMult(float m) {
        mult = m <= 0 ? 0 : Math.max(MIN, m);
        setText(getText());
    }

    @Override
    public void setText(CharSequence text, BufferType type) {
        if (mult > 0 && text != null && text.length() > 0) {
            SpannableStringBuilder b = new SpannableStringBuilder(text);
            for (Exact old : b.getSpans(0, b.length(), Exact.class)) b.removeSpan(old);
            b.setSpan(new Exact(Math.round(mult * getTextSize()), Math.round(LowSpan.EXTRA_BELOW * getTextSize())), 0, b.length(), Spanned.SPAN_INCLUSIVE_INCLUSIVE);
            super.setText(b, BufferType.SPANNABLE);
        } else {
            super.setText(text, type);
        }
    }

    @Override
    public void setTextSize(int unit, float size) {
        super.setTextSize(unit, size);
        if (mult > 0) setText(getText());
    }

    /**
     * Fixes every line it covers to {@code height} px, split above and below the baseline as Mukta's marks need. A line
     * with a subscript gets {@code extraBelow} px more.
     */
    static final class Exact implements LineHeightSpan {
        private final int height;
        private final int extraBelow;

        Exact(final int height, final int extraBelow) {
            this.height = height;
            this.extraBelow = extraBelow;
        }

        @Override
        public void chooseHeight(CharSequence text, int start, int end, int spanstartv, int lineHeight, Paint.FontMetricsInt fm) {
            int above = Math.round(height * ABOVE);
            fm.ascent = fm.top = -above;
            boolean hasSubscript = text instanceof Spanned && ((Spanned) text).getSpans(start, end, LowSpan.class).length > 0;
            fm.descent = fm.bottom = height - above + (hasSubscript ? extraBelow : 0);
        }
    }
}
