package com.keelson.app.store;

import android.content.Context;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The one {@link Progress} for the app, loaded from filesDir/progress.txt. Saves are encoded on the calling thread
 * and written on a background thread to progress.tmp, then renamed over the real file, so a crash mid-write never
 * leaves a half-written file.
 */
public final class Store {
    private Store() {}

    private static final String FILE = "progress.txt", TMP = "progress.tmp";
    private static Progress progress;
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor();

    private static boolean saveBlocked;
    private static IOException readError;

    public static synchronized Progress get(Context c) {
        if (progress == null) {
            progress = load(c.getFilesDir());
            if (readError != null) Log.w("KeelsonStore", "could not read progress; " + (saveBlocked ? "saving blocked" : "moved aside"), readError);
        }
        return progress;
    }

    /**
     * Reads the progress file in {@code dir}. If it exists but cannot be read, it is renamed aside
     * (progress.unreadable-&lt;time&gt;) so the next save cannot overwrite it; if even that fails, saving is blocked.
     */
    static synchronized Progress load(File dir) {
        saveBlocked = false;
        readError = null;
        File f = new File(dir, FILE);
        String text = "";
        if (f.exists()) {
            try {
                text = read(f);
            } catch (IOException e) {
                readError = e;
                File aside = new File(dir, "progress.unreadable-" + System.currentTimeMillis());
                if (!f.renameTo(aside)) saveBlocked = true;
            }
        }
        return ProgressCodec.decode(text);
    }

    /** False after a progress file could be neither read nor moved aside. */
    static synchronized boolean canSave() {
        return !saveBlocked;
    }

    public static void save(Context c) {
        final String text;
        synchronized (Store.class) {
            if (progress == null || saveBlocked) return;
            text = ProgressCodec.encode(progress);
        }
        final File dir = c.getApplicationContext().getFilesDir();
        WRITER.execute(new Runnable() {
            @Override
            public void run() {
                write(dir, text);
            }
        });
    }

    /** Forgets everything (Settings, Reset progress). */
    public static synchronized void reset(Context c) {
        Progress fresh = new Progress();
        if (progress != null) {
            fresh.examDate = progress.examDate;
            fresh.examDateSet = progress.examDateSet;
            fresh.exam = progress.exam;
            fresh.goal = progress.goal;
            fresh.goalCustom = progress.goalCustom;
            fresh.remind = progress.remind;
            fresh.remindAt = progress.remindAt.clone();
            fresh.theme = progress.theme;
            fresh.colours = progress.colours;
            fresh.themeAsked = progress.themeAsked;
            fresh.guidesSeen.addAll(progress.guidesSeen);
        }
        progress = fresh;
        save(c);
    }

    static void write(File dir, String text) {
        File tmp = new File(dir, TMP);
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        } catch (IOException e) {
            Log.w("KeelsonStore", "could not write progress", e);
            return;
        }
        if (!tmp.renameTo(new File(dir, FILE))) Log.w("KeelsonStore", "could not replace progress file");
    }

    private static String read(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
            return new String(b.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
