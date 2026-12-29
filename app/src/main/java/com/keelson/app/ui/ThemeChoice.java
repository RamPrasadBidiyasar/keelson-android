package com.keelson.app.ui;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.keelson.app.R;
import com.keelson.app.store.Progress;
import com.keelson.app.store.Store;

/** The look controls shared by Settings and the first-open colour screen: light/dark chips and colour swatches. */
public final class ThemeChoice {
    private ThemeChoice() {}

    /** Like phone, light or dark. Rebuilds the screen when the palette changes, else calls {@code redraw}. */
    public static LinearLayout modes(final Activity a, final Runnable redraw) {
        LinearLayout modes = UI.row(a);
        String[][] options = {{Shade.SYSTEM, "Like phone"}, {Shade.LIGHT, "Light"}, {Shade.DARK, "Dark"}};
        Progress p = Store.get(a);
        for (int k = 0; k < options.length; k++) {
            final String mode = options[k][0];
            TextView chip = UI.chip(a, options[k][1], mode.equals(p.theme));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Progress q = Store.get(a);
                    q.theme = mode;
                    if (UI.applyTheme(a, mode, q.colours)) a.recreate();
                    else redraw.run();
                }
            });
            LinearLayout.LayoutParams cl = UI.lpW(1);
            if (k > 0) cl.leftMargin = UI.dp(a, 8);
            modes.addView(chip, cl);
        }
        return modes;
    }

    /** One swatch per colour theme; tapping one recolours the app at once. */
    public static LinearLayout swatches(Activity a) {
        LinearLayout row = UI.row(a);
        for (Themes.Theme t : Themes.ALL) row.addView(swatch(a, t, t.id.equals(UI.colours)), UI.lpW(1));
        return row;
    }

    /** One colour theme: its main colour as a dot on its own paper, named below; ticked when in use. */
    private static View swatch(final Activity a, final Themes.Theme t, boolean on) {
        int[] c = UI.swatch(t.id);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        UI.pad(col, 0, 6, 0, 6);
        FrameLayout ring = new FrameLayout(a);
        ring.setBackground(UI.outline(a, c[0], 999, on ? UI.INK : UI.LINE, on ? 2 : 1));
        View dot = new View(a);
        dot.setBackground(UI.rr(a, c[1], 999));
        FrameLayout.LayoutParams dl = new FrameLayout.LayoutParams(UI.dp(a, 26), UI.dp(a, 26), Gravity.CENTER);
        ring.addView(dot, dl);
        if (on) {
            ImageView tick = new ImageView(a);
            tick.setImageResource(R.drawable.ic_tick);
            tick.setColorFilter(UI.dark ? c[0] : 0xFFFFFFFF);
            ring.addView(tick, new FrameLayout.LayoutParams(UI.dp(a, 16), UI.dp(a, 16), Gravity.CENTER));
        }
        col.addView(ring, new LinearLayout.LayoutParams(UI.dp(a, 44), UI.dp(a, 44)));
        TextView name = UI.text(a, t.name, 13, on ? UI.INK : UI.MUTED, on ? UI.SEMI : UI.REG);
        name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(-2, -2);
        nl.topMargin = UI.dp(a, 4);
        col.addView(name, nl);
        col.setContentDescription(t.name + " colour" + (on ? ", selected" : ""));
        col.setBackground(UI.press(a, null, 12));
        col.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Progress p = Store.get(a);
                p.colours = t.id;
                if (UI.applyTheme(a, p.theme, t.id)) a.recreate();
            }
        });
        return col;
    }
}
