package com.keelson.app.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.keelson.app.ui.widget.LowSpan;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shows question text as the content files write it: {@code _{x}} is a subscript, and lines between two lines of three
 * backticks are code or a table, which keeps its columns and scrolls sideways.
 */
public final class RichText {

    private static final Pattern SUBSCRIPT = Pattern.compile("_\\{([^}]*)\\}");
    private static final String FENCE = "```";
    private static final int CODE_SP = 13;

    private RichText() {
    }

    /**
     * Formats text without code blocks, such as an option.
     *
     * @param text Text that may hold subscripts
     * @return The styled text
     */
    public static CharSequence inline(final String text) {
        Matcher matcher = SUBSCRIPT.matcher(text);
        SpannableStringBuilder styled = new SpannableStringBuilder();
        int copied = 0;
        while (matcher.find()) {
            styled.append(text, copied, matcher.start());
            int start = styled.length();
            styled.append(matcher.group(1));
            styled.setSpan(new LowSpan(), start, styled.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            copied = matcher.end();
        }
        return styled.append(text, copied, text.length());
    }

    /**
     * Adds text and code blocks below each other.
     *
     * @param into     Column to add to
     * @param text     Text with optional code blocks
     * @param size     Text size in sp
     * @param typeface Typeface of the text outside code
     */
    public static void add(final LinearLayout into, final String text, final float size, final Typeface typeface) {
        Context context = into.getContext();
        String[] parts = text.split(FENCE);
        for (int index = 0; index < parts.length; index++) {
            boolean isCode = index % 2 == 1;
            String part = parts[index].replaceAll("^\\n+|\\s+$", "");
            if (!part.isEmpty()) {
                View view = isCode ? codeBlock(context, part) : UI.lines(UI.text(context, inline(part), size, UI.INK, typeface), 1.35f);
                UI.add(into, view, 10);
            }
        }
    }

    private static View codeBlock(final Context context, final String code) {
        TextView text = new TextView(context);
        text.setText(code);
        text.setTypeface(Typeface.MONOSPACE);
        text.setTextSize(CODE_SP);
        text.setTextColor(UI.INK);
        text.setHorizontallyScrolling(true);
        UI.pad(text, 12, 10, 12, 10);
        HorizontalScrollView scroller = new HorizontalScrollView(context);
        scroller.setBackground(UI.outline(context, UI.HOVER, 10, UI.LINE, 1));
        scroller.setHorizontalScrollBarEnabled(true);
        scroller.setScrollbarFadingEnabled(false);
        scroller.addView(text);
        return scroller;
    }
}
