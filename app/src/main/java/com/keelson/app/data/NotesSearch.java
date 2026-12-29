package com.keelson.app.data;

import android.content.Context;
import android.text.Html;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Finds words in the notes. The chapters are read as plain text once, at the first search.
 */
public final class NotesSearch {

    /** Characters of text shown before and after the found words. */
    private static final int CONTEXT_BEFORE = 40, CONTEXT_AFTER = 80;

    private final Map<NotesIndex.Chapter, String> textByChapter = new LinkedHashMap<>();

    /**
     * A chapter that contains the words.
     */
    public static final class Hit {
        public final NotesIndex.Chapter chapter;
        /** The text around the first place where the words stand. */
        public final String excerpt;
        /** How many times the words stand in the chapter. */
        public final int count;

        Hit(final NotesIndex.Chapter chapter, final String excerpt, final int count) {
            this.chapter = chapter;
            this.excerpt = excerpt;
            this.count = count;
        }
    }

    /**
     * Reads all chapters of the notes.
     *
     * @param context Context that can open the assets
     * @param index   Index of the notes
     */
    public NotesSearch(final Context context, final NotesIndex index) {
        for (String subject : index.subjects()) {
            for (NotesIndex.Chapter chapter : index.chapters(subject)) {
                textByChapter.put(chapter, plainText(context, chapter));
            }
        }
    }

    private static String plainText(final Context context, final NotesIndex.Chapter chapter) {
        try (InputStream asset = context.getAssets().open(chapter.asset())) {
            ByteArrayOutputStream content = new ByteArrayOutputStream();
            byte[] buffer = new byte[16384];
            int length;
            while ((length = asset.read(buffer)) > 0) {
                content.write(buffer, 0, length);
            }
            String html = new String(content.toByteArray(), StandardCharsets.UTF_8);
            // A space after each tag keeps the words of neighbouring table cells apart.
            return Html.fromHtml(html.replace(">", "> "), Html.FROM_HTML_MODE_COMPACT).toString().replaceAll("[\\s\\uFFFC]+", " ");
        } catch (IOException ex) {
            Log.e("KeelsonNotes", "could not read " + chapter.asset(), ex);
            return "";
        }
    }

    /**
     * Finds the chapters with the given words, standing next to each other and in any case.
     *
     * @param words Words to look for, not empty
     * @return Chapters in reading order; empty when nothing is found
     */
    public List<Hit> find(final String words) {
        String wanted = words.toLowerCase(Locale.ROOT);
        List<Hit> hits = new ArrayList<>();
        for (Map.Entry<NotesIndex.Chapter, String> entry : textByChapter.entrySet()) {
            String text = entry.getValue(), lowerCase = text.toLowerCase(Locale.ROOT);
            int first = lowerCase.indexOf(wanted), count = 0;
            for (int at = first; at >= 0; at = lowerCase.indexOf(wanted, at + wanted.length())) {
                count++;
            }
            if (count > 0) {
                int from = Math.max(0, first - CONTEXT_BEFORE), to = Math.min(text.length(), first + wanted.length() + CONTEXT_AFTER);
                hits.add(new Hit(entry.getKey(), "… " + text.substring(from, to).trim() + " …", count));
            }
        }
        return hits;
    }
}
