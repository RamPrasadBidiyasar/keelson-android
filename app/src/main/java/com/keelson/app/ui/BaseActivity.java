package com.keelson.app.ui;

import com.keelson.app.R;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import com.keelson.app.store.Progress;
import com.keelson.app.store.Store;

/** Paper background, Mukta loaded, and a screen = scrolling body (+ optional tab bar at the bottom). */
public abstract class BaseActivity extends Activity {
    protected ScrollView scroll;
    /** The theme this screen was built in; it is rebuilt if that changes while it is in the background. */
    private boolean builtDark;
    private String builtColours;

    @Override
    protected void onCreate(Bundle state) {
        UI.applyTheme(this, progress().theme, progress().colours);
        builtDark = UI.dark;
        builtColours = UI.colours;
        getTheme().applyStyle(accentStyle(), true);
        super.onCreate(state);
        UI.load(this);
        paintWindow();
    }

    @Override
    protected void onResume() {
        super.onResume();
        UI.applyTheme(this, progress().theme, progress().colours);
        if (UI.dark != builtDark || !UI.colours.equals(builtColours)) recreate();
    }

    /** Android's own controls (switches, pickers, the text cursor) in the colour theme's main colour. */
    private int accentStyle() {
        boolean d = UI.dark;
        switch (UI.colours) {
            case "teal": return d ? R.style.Accent_teal_Dark : R.style.Accent_teal;
            case "plum": return d ? R.style.Accent_plum_Dark : R.style.Accent_plum;
            case "slate": return d ? R.style.Accent_slate_Dark : R.style.Accent_slate;
            case "clay": return d ? R.style.Accent_clay_Dark : R.style.Accent_clay;
            default: return d ? R.style.Accent_indigo_Dark : R.style.Accent_indigo;
        }
    }

    /** Window, status bar and navigation bar in the theme's paper and card colours. */
    private void paintWindow() {
        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(UI.PAPER));
        w.setStatusBarColor(UI.PAPER);
        w.setNavigationBarColor(UI.CARD);
        View decor = w.getDecorView();
        int flags = decor.getSystemUiVisibility() & ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        if (!UI.dark) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        decor.setSystemUiVisibility(flags);
    }

    /** The back button first closes a guide that is showing; otherwise it acts as usual. */
    @Override
    public void onBackPressed() {
        if (!Guide.dismiss(this)) super.onBackPressed();
    }

    protected Progress progress() {
        return Store.get(this);
    }

    /** Body in a ScrollView with the page padding (14dp top, 20dp sides); tab is a TabBar constant or -1. */
    protected LinearLayout screen(int tab) {
        LinearLayout body = UI.col(this);
        UI.pad(body, 20, 14, 20, 20);
        setScreen(body, tab, true);
        return body;
    }

    /** Puts {@code content} on screen, scrolling or not, with the tab bar when {@code tab >= 0}. */
    protected void setScreen(View content, int tab, boolean scrolls) {
        LinearLayout root = UI.col(this);
        root.setBackgroundColor(UI.PAPER);
        View main = content;
        if (scrolls) {
            scroll = new ScrollView(this);
            scroll.setFillViewport(true);
            scroll.setClipToPadding(false);
            scroll.setVerticalScrollBarEnabled(false);
            scroll.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            main = scroll;
        }
        root.addView(main, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        if (tab >= 0) root.addView(TabBar.create(this, tab));
        setContentView(root);
    }

    @Override
    protected void onPause() {
        super.onPause();
        Store.save(this);
    }
}
