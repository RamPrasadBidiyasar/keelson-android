package com.keelson.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.keelson.app.R;

/** Colours, type and small view builders taken from the design canvas. */
public final class UI {
    private UI() {}

    // The palette below is the light theme; applyTheme() swaps in the dark one. In the dark theme the brand and
    // feedback colours turn light and CARD (the surface) is also the text colour on them, as in Material's dark scheme.
    // NAVY cards stay dark in both, so text on them uses ON_NAVY, never CARD.
    // Surfaces and lines
    public static int PAPER, CARD, LINE, LINE_OPT, LINE_SOFT, DIVIDER, BTN_LINE, HOVER, CHIP_BG;
    // Text
    public static int INK, INK2, MUTED, BODY, DISABLED_BG, DISABLED_INK;
    // Brand
    public static int INDIGO, INDIGO_DARK, INDIGO_SOFT, INDIGO_BG, INDIGO_ON, NAVY, NAVY_TRACK, NAVY_SOFT;
    // Feedback
    public static int CORRECT, CORRECT_BG, CORRECT_INK, WRONG, WRONG_BG, WRONG_INK, WRONG_SEG, SAFFRON, SAFFRON_BG,
            SAFFRON_INK, SAFFRON_ICON, WEAK, SKIPPED;
    /** Text on a NAVY card, in both themes. */
    public static final int ON_NAVY = 0xFFFFFFFF;
    /** Whether the dark palette is in use. */
    public static boolean dark;
    /** The colour theme in use, an id from {@link Themes}. */
    public static String colours = Themes.INDIGO;

    static {
        palette(false, Themes.INDIGO);
    }

    /**
     * Picks light or dark from Progress.theme and the phone's night mode, and the colour theme from Progress.colours;
     * true if that changed the palette.
     */
    public static boolean applyTheme(Context c, String mode, String colourTheme) {
        int night = c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        boolean d = Shade.dark(mode, night == android.content.res.Configuration.UI_MODE_NIGHT_YES);
        String id = Themes.of(colourTheme).id;
        if (d == dark && id.equals(colours)) return false;
        palette(d, id);
        return true;
    }

    /** A colour written for the light theme, as it should look in light or dark. For green, red and saffron. */
    public static int dk(int light) {
        return dark ? Shade.flip(light) : light;
    }

    /** A paper, line or text grey written for the light theme, in the current mode and colour theme. */
    public static int nt(int light) {
        return Themes.neutral(colours, dk(light));
    }

    /** A shade of the main colour written for the light theme, in the current mode and colour theme. */
    public static int br(int light) {
        return Themes.brand(colours, dk(light), dark);
    }

    private static void palette(boolean d, String id) {
        dark = d;
        colours = id;
        base(d);
        PAPER = Themes.neutral(id, PAPER); CARD = Themes.neutral(id, CARD); LINE = Themes.neutral(id, LINE);
        LINE_OPT = Themes.neutral(id, LINE_OPT); LINE_SOFT = Themes.neutral(id, LINE_SOFT);
        DIVIDER = Themes.neutral(id, DIVIDER); BTN_LINE = Themes.neutral(id, BTN_LINE); HOVER = Themes.neutral(id, HOVER);
        CHIP_BG = Themes.neutral(id, CHIP_BG); INK = Themes.neutral(id, INK); INK2 = Themes.neutral(id, INK2);
        MUTED = Themes.neutral(id, MUTED); BODY = Themes.neutral(id, BODY); DISABLED_BG = Themes.neutral(id, DISABLED_BG);
        DISABLED_INK = Themes.neutral(id, DISABLED_INK); SKIPPED = Themes.neutral(id, SKIPPED);
        INDIGO = Themes.brand(id, INDIGO, d); INDIGO_DARK = Themes.brand(id, INDIGO_DARK, d);
        INDIGO_SOFT = Themes.brand(id, INDIGO_SOFT, d); INDIGO_BG = Themes.brand(id, INDIGO_BG, d);
        INDIGO_ON = Themes.brand(id, INDIGO_ON, d); NAVY = Themes.brand(id, NAVY, d); NAVY_TRACK = Themes.brand(id, NAVY_TRACK, d);
        NAVY_SOFT = Themes.brand(id, NAVY_SOFT, d);
    }

    /** A colour theme's paper and main colour in the current light or dark mode, for its swatch in Settings. */
    public static int[] swatch(String id) {
        return new int[] {Themes.neutral(id, dark ? 0xFF141311 : 0xFFF7F4EE), Themes.brand(id, dark ? 0xFFA4A7F6 : 0xFF3B3FB6, dark)};
    }

    /** The original indigo palette, light or dark; {@link #palette} then tints it to the colour theme. */
    private static void base(boolean d) {
        if (!d) {
            PAPER = 0xFFF7F4EE; CARD = 0xFFFFFFFF; LINE = 0xFFE7E1D6; LINE_OPT = 0xFFE2DBCE; LINE_SOFT = 0xFFEFEAE1;
            DIVIDER = 0xFFECE6DA; BTN_LINE = 0xFFD9D2C4; HOVER = 0xFFF4F0E8; CHIP_BG = 0xFFEFEAE1;
            INK = 0xFF1C1B19; INK2 = 0xFF5C574F; MUTED = 0xFF6B655C; BODY = 0xFF2E2B27; DISABLED_BG = 0xFFE4DFD4;
            DISABLED_INK = 0xFF8A8478;
            INDIGO = 0xFF3B3FB6; INDIGO_DARK = 0xFF2A2E8F; INDIGO_SOFT = 0xFFECE8F9; INDIGO_BG = 0xFFF3F2FD;
            INDIGO_ON = 0xFFD6D8FA; NAVY = 0xFF1F2156; NAVY_TRACK = 0xFF34377A; NAVY_SOFT = 0xFFC9CBF2;
            CORRECT = 0xFF1F7A4D; CORRECT_BG = 0xFFE3F3EA; CORRECT_INK = 0xFF17603C;
            WRONG = 0xFFB83A1E; WRONG_BG = 0xFFFBE8E2; WRONG_INK = 0xFF9A2F17; WRONG_SEG = 0xFFC2502C;
            SAFFRON = 0xFFE8860C; SAFFRON_BG = 0xFFFFF4E5; SAFFRON_INK = 0xFF9A4A06; SAFFRON_ICON = 0xFFB45309;
            WEAK = 0xFFD0612F; SKIPPED = 0xFFB8B0A2;
        } else {
            PAPER = 0xFF141311; CARD = 0xFF1F1D1A; LINE = 0xFF34302B; LINE_OPT = 0xFF3B3731; LINE_SOFT = 0xFF2B2824;
            DIVIDER = 0xFF2D2A26; BTN_LINE = 0xFF48433C; HOVER = 0xFF292622; CHIP_BG = 0xFF2B2824;
            INK = 0xFFEEEAE3; INK2 = 0xFFBDB6AA; MUTED = 0xFFA39C90; BODY = 0xFFDDD8CF; DISABLED_BG = 0xFF2F2C28;
            DISABLED_INK = 0xFF7D776D;
            INDIGO = 0xFFA4A7F6; INDIGO_DARK = 0xFFBDC0F9; INDIGO_SOFT = 0xFF2C2B54; INDIGO_BG = 0xFF23223F;
            INDIGO_ON = 0xFF2E3178; NAVY = 0xFF252860; NAVY_TRACK = 0xFF3B3F88; NAVY_SOFT = 0xFFC9CBF2;
            CORRECT = 0xFF74CF9F; CORRECT_BG = 0xFF17301F; CORRECT_INK = 0xFF95DCB4;
            WRONG = 0xFFF28E72; WRONG_BG = 0xFF3B1E16; WRONG_INK = 0xFFF6A991; WRONG_SEG = 0xFFE2764F;
            SAFFRON = 0xFFF5A63F; SAFFRON_BG = 0xFF3A2A12; SAFFRON_INK = 0xFFF6BD6E; SAFFRON_ICON = 0xFFF2A447;
            WEAK = 0xFFE88A5C; SKIPPED = 0xFF6F695F;
        }
    }

    public static Typeface REG = Typeface.DEFAULT, SEMI = Typeface.DEFAULT_BOLD, BOLD = Typeface.DEFAULT_BOLD;
    private static boolean loaded;

    public static void load(Context c) {
        if (loaded) return;
        REG = c.getResources().getFont(R.font.mukta_regular);
        SEMI = c.getResources().getFont(R.font.mukta_semibold);
        BOLD = c.getResources().getFont(R.font.mukta_bold);
        loaded = true;
    }

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    /** A width that grows with the phone's text size, for columns that hold text. */
    public static int sp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, c.getResources().getDisplayMetrics()));
    }

    public static TextView text(Context c, CharSequence s, float sp, int color, Typeface tf) {
        TextView t = new com.keelson.app.ui.widget.HText(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(tf);
        t.setIncludeFontPadding(true);
        return t;
    }

    /** Line height as a multiple of the text size, as the canvas's CSS line-height values (at least 1.3, see HText). */
    public static TextView lines(TextView t, float mult) {
        if (t instanceof com.keelson.app.ui.widget.HText) ((com.keelson.app.ui.widget.HText) t).setLineMult(mult);
        else t.setLineSpacing(0, mult);
        return t;
    }

    /** A span that sets its run in Mukta Bold (StyleSpan(BOLD) would fake-bold Mukta Regular). */
    public static Object boldSpan() {
        return new Face(BOLD);
    }

    /** A typeface span that works below API 28 (TypefaceSpan(Typeface) is 28+). */
    public static final class Face extends android.text.style.MetricAffectingSpan {
        private final Typeface tf;

        public Face(Typeface tf) {
            this.tf = tf;
        }

        @Override
        public void updateDrawState(android.text.TextPaint p) {
            p.setTypeface(tf);
        }

        @Override
        public void updateMeasureState(android.text.TextPaint p) {
            p.setTypeface(tf);
        }
    }

    public static TextView ellipsize(TextView t, int maxLines) {
        t.setMaxLines(maxLines);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    public static GradientDrawable rr(Context c, int fill, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    public static GradientDrawable outline(Context c, int fill, float radiusDp, int stroke, float strokeDp) {
        GradientDrawable g = rr(c, fill, radiusDp);
        g.setStroke(Math.max(1, Math.round(dp(c, strokeDp * 10) / 10f)), stroke);
        return g;
    }

    /** Ripple on top of a background, for anything tappable. */
    public static Drawable press(Context c, Drawable bg, float radiusDp) {
        return new RippleDrawable(ColorStateList.valueOf(dark ? 0x22FFFFFF : 0x14000000), bg, rr(c, 0xFF000000, radiusDp));
    }

    public static void pressable(View v, float radiusDp) {
        Context c = v.getContext();
        v.setBackground(press(c, v.getBackground() == null ? rr(c, 0x00000000, radiusDp) : v.getBackground(), radiusDp));
        v.setClickable(true);
        v.setFocusable(true);
    }

    public static void pad(View v, float l, float t, float r, float b) {
        Context c = v.getContext();
        v.setPadding(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
    }

    public static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lpW(float weight) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
    }

    public static LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    /** Adds {@code child} below the previous child with a gap, as CSS flex gap does. */
    public static void add(LinearLayout parent, View child, float gapDp) {
        LinearLayout.LayoutParams p = child.getLayoutParams() instanceof LinearLayout.LayoutParams
                ? (LinearLayout.LayoutParams) child.getLayoutParams() : matchWrap();
        if (!(child.getLayoutParams() instanceof LinearLayout.LayoutParams) && parent.getOrientation() == LinearLayout.HORIZONTAL) {
            // side by side, a child takes its own width (as in a CSS flex row), not the whole row
            p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        if (parent.getChildCount() > 0) {
            int g = dp(parent.getContext(), gapDp);
            if (parent.getOrientation() == LinearLayout.VERTICAL) p.topMargin = g; else p.leftMargin = g;
        }
        parent.addView(child, p);
    }

    /** White card with the canvas border (1px #E7E1D6). */
    public static LinearLayout card(Context c, float radiusDp) {
        LinearLayout l = col(c);
        l.setBackground(outline(c, CARD, radiusDp, LINE, 1));
        return l;
    }

    public static ImageView icon(Context c, int res, int color, float sizeDp) {
        ImageView i = new ImageView(c);
        i.setImageResource(res);
        i.setImageTintList(ColorStateList.valueOf(color));
        i.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return i;
    }

    /** Rounded square icon tile, as in the Home plan list (36dp, radius 10). */
    public static FrameLayout iconTile(Context c, int res, int bg, int fg) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(rr(c, bg, 10));
        ImageView i = new ImageView(c);
        i.setImageResource(res);
        i.setImageTintList(ColorStateList.valueOf(fg));
        f.addView(i, new FrameLayout.LayoutParams(dp(c, 18), dp(c, 18), Gravity.CENTER));
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(c, 36), dp(c, 36)));
        return f;
    }

    /** Small rounded label (6dp radius), e.g. the format tag above a question. */
    public static TextView tag(Context c, CharSequence s, int bg, int fg) {
        TextView t = text(c, s, 12, fg, BOLD);
        t.setBackground(rr(c, bg, 6));
        pad(t, 8, 1, 8, 1);
        return t;
    }

    /** Pill (999 radius) label. */
    public static TextView pill(Context c, CharSequence s, float sp, int bg, int fg) {
        TextView t = text(c, s, sp, fg, BOLD);
        t.setBackground(rr(c, bg, 999));
        pad(t, 8, 2, 8, 2);
        return t;
    }

    /** Filter chip (.chip on the Subjects and Notes boards): 13px 600, 34 tall, ink when on. */
    public static TextView chip(Context c, CharSequence s, boolean on) {
        TextView t = text(c, s, 13, on ? CARD : nt(0xFF3E3A34), SEMI);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, 34));
        t.setBackground(press(c, on ? rr(c, INK, 999) : outline(c, CARD, 999, nt(0xFFE0D9CC), 1), 999));
        pad(t, 12, 0, 12, 0);
        return t;
    }

    /**
     * Keeps a full-width button's leading icon next to its label, the pair centred together (a CSS
     * inline-flex button), instead of the icon at the left edge and the label centred in what is left.
     */
    public static void hugIcon(final TextView t) {
        final int min = dp(t.getContext(), 14);
        final Runnable fit = new Runnable() {
            @Override
            public void run() {
                int w = t.getWidth();
                Drawable d = t.getCompoundDrawables()[0];
                if (w == 0 || d == null) return;
                int content = (int) Math.ceil(t.getPaint().measureText(t.getText().toString()))
                        + d.getBounds().width() + t.getCompoundDrawablePadding();
                int side = Math.max(min, (w - content) / 2);
                if (t.getPaddingLeft() != side || t.getPaddingRight() != side) {
                    t.setPadding(side, t.getPaddingTop(), side, t.getPaddingBottom());
                }
            }
        };
        t.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int l, int tp, int r, int b, int ol, int ot, int or, int ob) {
                if (r - l != or - ol) t.post(fit);
            }
        });
        t.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(android.text.Editable e) {
                t.post(fit);
            }
        });
    }

    /** Back link as on the Topic board: chevron and label in indigo, 15sp semibold. */
    public static TextView backLink(final android.app.Activity a, CharSequence label) {
        TextView t = text(a, label, 15, INDIGO, SEMI);
        Drawable d = a.getDrawable(R.drawable.ic_back).mutate();
        int s = dp(a, 20);
        d.setBounds(0, 0, s, s);
        d.setTint(INDIGO);
        t.setCompoundDrawables(d, null, null, null);
        t.setCompoundDrawablePadding(dp(a, 4));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setMinHeight(dp(a, 32));
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.finish();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        t.setLayoutParams(lp);
        return t;
    }

    /** Screen title with a muted note at the right, bottoms aligned (Subjects, Revision, Mocks boards). */
    public static LinearLayout titleRow(Context c, CharSequence title, CharSequence note) {
        LinearLayout r = row(c);
        r.setGravity(Gravity.BOTTOM);
        r.addView(text(c, title, 26, INK, BOLD), lpW(1));
        if (note != null) r.addView(text(c, note, 13, MUTED, REG));
        return r;
    }

    /** The canvas's 52dp button (.btn): 14 radius, Mukta 700 17px. */
    public static TextView button(Context c, CharSequence s, int bg, int fg) {
        TextView t = text(c, s, 17, fg, BOLD);
        t.setGravity(Gravity.CENTER);
        t.setBackground(press(c, rr(c, bg, 14), 14));
        t.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 52)));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    public static TextView outlineButton(Context c, CharSequence s, int fg) {
        TextView t = button(c, s, 0, fg);
        t.setBackground(press(c, outline(c, 0x00000000, 14, BTN_LINE, 1.5f), 14));
        return t;
    }

    /** A button label followed by the arrow icon right after the words, as on "Next →". */
    public static void withArrow(TextView t) {
        Drawable d = t.getContext().getDrawable(R.drawable.ic_arrow).mutate();
        int s = dp(t.getContext(), 20);
        d.setBounds(0, 0, s, s);
        d.setTint(t.getCurrentTextColor());
        android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder(t.getText());
        b.append("\u2009 ");
        b.setSpan(new InlineIcon(d, dp(t.getContext(), 8)), b.length() - 1, b.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        t.setText(b);
    }

    /** Draws a drawable inline, centred on the text's middle, with {@code gap} px before it. */
    static final class InlineIcon extends android.text.style.ReplacementSpan {
        private final Drawable d;
        private final int gap;

        InlineIcon(Drawable d, int gap) {
            this.d = d;
            this.gap = gap;
        }

        @Override
        public int getSize(android.graphics.Paint p, CharSequence text, int start, int end, android.graphics.Paint.FontMetricsInt fm) {
            return gap + d.getBounds().width();
        }

        @Override
        public void draw(android.graphics.Canvas c, CharSequence text, int start, int end, float x, int top, int y, int bottom,
                         android.graphics.Paint p) {
            android.graphics.Paint.FontMetrics m = p.getFontMetrics();
            float mid = y - (p.getTextSize() * 0.36f);
            c.save();
            c.translate(x + gap, mid - d.getBounds().height() / 2f);
            d.draw(c);
            c.restore();
        }
    }

    public static View space(Context c, float dp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, dp), dp(c, dp)));
        return v;
    }

    public static View divider(Context c, int color) {
        View v = new View(c);
        v.setBackgroundColor(color);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 1))));
        return v;
    }

    private static final String[] MONTHS = {"January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};

    /** Weekday and date as on Home: "Tuesday, 15 December". */
    public static String weekdayDate(java.time.LocalDate d) {
        String[] days = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
        return days[d.getDayOfWeek().getValue() - 1] + ", " + d.getDayOfMonth() + " " + MONTHS[d.getMonthValue() - 1];
    }

    /**
     * Formats a date with its year.
     *
     * @param date Date to show
     * @return Text such as "30 June 2028"
     */
    public static String fullDate(final java.time.LocalDate date) {
        return date.getDayOfMonth() + " " + MONTHS[date.getMonthValue() - 1] + " " + date.getYear();
    }
}
