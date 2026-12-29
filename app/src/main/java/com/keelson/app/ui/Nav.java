package com.keelson.app.ui;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.widget.Toast;

/** Opens screens by name, so screens can link to ones built later without a compile-time dependency. */
public final class Nav {
    private Nav() {}

    public static Intent intent(Activity a, String screen) {
        Intent i = new Intent();
        i.setClassName(a, "com.keelson.app.ui.screen." + screen);
        return i;
    }

    public static void open(Activity a, Intent i) {
        try {
            a.startActivity(i);
            if (Anim.on()) a.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(a, "Not available yet", Toast.LENGTH_SHORT).show();
        }
    }

    public static void open(Activity a, String screen) {
        open(a, intent(a, screen));
    }

    /** Practice a subject, topic or explicit list of ids. Any of them may be null. */
    public static void practice(Activity a, String subject, String topic, String mode, String[] ids, String title) {
        practice(a, subject, topic, mode, ids, title, false, 0);
    }

    /** As above; {@code timed} plays a timed set, {@code size} > 0 overrides the set size. */
    public static void practice(Activity a, String subject, String topic, String mode, String[] ids, String title,
                                boolean timed, int size) {
        Intent i = intent(a, "PracticeActivity");
        if (timed) i.putExtra("timed", true);
        if (size > 0) i.putExtra("size", size);
        if (subject != null) i.putExtra("subject", subject);
        if (topic != null) i.putExtra("topic", topic);
        if (mode != null) i.putExtra("mode", mode);
        if (ids != null) i.putExtra("ids", ids);
        if (title != null) i.putExtra("title", title);
        open(a, i);
    }

    /** A practice set drawn from several topics of one subject (a notes chapter that spans them). */
    public static void practiceTopics(Activity a, String subject, String[] topics, String title) {
        Intent i = intent(a, "PracticeActivity");
        i.putExtra("subject", subject);
        i.putExtra("topics", topics);
        i.putExtra("title", title);
        open(a, i);
    }

    /**
     * Opens a subject's notes.
     *
     * @param from    Screen that asks
     * @param subject Subject code
     * @param topic   Topic whose chapter should open at once, or null for the chapter list
     */
    public static void notesFor(final Activity from, final String subject, final String topic) {
        Intent intent = intent(from, "NotesActivity");
        intent.putExtra("subject", subject);
        if (topic != null) {
            intent.putExtra("topic", topic);
        }
        open(from, intent);
    }

    /** A subject's Topic screen. */
    public static void subject(Activity a, String code) {
        Intent i = intent(a, "TopicActivity");
        i.putExtra("subject", code);
        open(a, i);
    }

    /** The notes reader at a chapter ("raj/02"). */
    public static void chapter(Activity a, String key) {
        Intent i = intent(a, "NoteReaderActivity");
        i.putExtra("key", key);
        open(a, i);
    }
}
