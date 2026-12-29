package com.keelson.app.ui.widget;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** Lays children left to right and starts a new line when the next one would not fit (CSS flex-wrap). */
public class FlowRow extends ViewGroup {
    private final int gapX, gapY;

    public FlowRow(Context c, int gapXPx, int gapYPx) {
        super(c);
        gapX = gapXPx;
        gapY = gapYPx;
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int max = MeasureSpec.getSize(wSpec) - getPaddingLeft() - getPaddingRight();
        int x = 0, y = 0, lineH = 0, widest = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            v.measure(MeasureSpec.makeMeasureSpec(max, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            int w = v.getMeasuredWidth();
            if (x > 0 && x + gapX + w > max) {
                y += lineH + gapY;
                x = 0;
                lineH = 0;
            }
            x += (x > 0 ? gapX : 0) + w;
            lineH = Math.max(lineH, v.getMeasuredHeight());
            widest = Math.max(widest, x);
        }
        setMeasuredDimension(resolveSize(widest + getPaddingLeft() + getPaddingRight(), wSpec),
                y + lineH + getPaddingTop() + getPaddingBottom());
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int max = r - l - getPaddingLeft() - getPaddingRight();
        int x = 0, y = 0, lineH = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            int w = v.getMeasuredWidth(), h = v.getMeasuredHeight();
            if (x > 0 && x + gapX + w > max) {
                y += lineH + gapY;
                x = 0;
                lineH = 0;
            }
            if (x > 0) x += gapX;
            v.layout(getPaddingLeft() + x, getPaddingTop() + y, getPaddingLeft() + x + w, getPaddingTop() + y + h);
            x += w;
            lineH = Math.max(lineH, h);
        }
    }

    @Override
    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
    }
}
