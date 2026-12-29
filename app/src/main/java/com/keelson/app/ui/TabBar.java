package com.keelson.app.ui;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.keelson.app.R;

/**
 * The bottom bar from the TabBar board: Today, Subjects, Tests, Revision, Progress. White, 1px top line, 60dp tall (the canvas's 76dp included the phone's home-indicator strip, which Android draws
 * below the app itself), 22dp icons,
 * 12sp labels, indigo for the current tab. Home stays at the bottom of the back stack; other tabs replace each other.
 */
public final class TabBar {
    private TabBar() {}

    public static final int HOME = 0, SUBJECTS = 1, MOCKS = 2, REVISION = 3, PROGRESS = 4;
    private static final String[] LABELS = {"Today", "Subjects", "Tests", "Revision", "Progress"};
    private static final int[] ICONS = {R.drawable.ic_home, R.drawable.ic_grid, R.drawable.ic_timer, R.drawable.ic_cycle, R.drawable.ic_bars};
    private static final String[] SCREENS = {"HomeActivity", "SubjectsActivity", "MocksActivity", "RevisionActivity", "ProgressActivity"};

    public static View create(final Activity a, final int selected) {
        Context c = a;
        LinearLayout bar = UI.row(c);
        bar.setGravity(Gravity.TOP);
        GradientDrawable line = new GradientDrawable();
        line.setColor(UI.LINE);
        LayerDrawable bg = new LayerDrawable(new android.graphics.drawable.Drawable[]{line, UI.rr(c, UI.CARD, 0)});
        bg.setLayerInset(1, 0, Math.max(1, UI.dp(c, 1)), 0, 0);
        bar.setBackground(bg);
        bar.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UI.dp(c, 60)));
        for (int i = 0; i < LABELS.length; i++) {
            final int tab = i;
            int color = i == selected ? UI.INDIGO : UI.MUTED;
            LinearLayout t = UI.col(c);
            t.setGravity(Gravity.CENTER);
            t.addView(UI.icon(c, ICONS[i], color, 22));
            TextView label = UI.text(c, LABELS[i], 12, color, UI.SEMI);
            LinearLayout.LayoutParams p = UI.lp(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            p.topMargin = UI.dp(c, 1);
            t.addView(label, p);
            t.setContentDescription(LABELS[i]);
            t.setBackground(UI.press(c, UI.rr(c, 0, 0), 0));
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (tab != selected) open(a, tab, selected);
                }
            });
            bar.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1));
        }
        return bar;
    }

    static void open(Activity a, int tab, int from) {
        Intent i = new Intent();
        i.setClassName(a, "com.keelson.app.ui.screen." + SCREENS[tab]);
        if (tab == HOME) i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try {
            a.startActivity(i);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(a, "Not available yet", Toast.LENGTH_SHORT).show();
            return;
        }
        if (Anim.on()) a.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        else a.overridePendingTransition(0, 0);
        if (from != HOME) a.finish();
    }
}
