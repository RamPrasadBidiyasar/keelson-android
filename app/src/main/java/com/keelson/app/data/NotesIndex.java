package com.keelson.app.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Notes chapters from assets/notes/index.tsv (built by tools/pack_notes.py). */
public final class NotesIndex {
    public static final int TODO = 0, MID = 1, DONE = 2;

    public static final class Chapter {
        public final String subject, key, title, type, description;
        public final int no;
        /** Bank topics this chapter practises; empty when none. */
        public final List<String> topics;

        Chapter(String subject, String key, int no, String title, String type, List<String> topics, String description) {
            this.subject = subject;
            this.key = key;
            this.no = no;
            this.title = title;
            this.type = type;
            this.topics = topics;
            this.description = description;
        }

        public boolean isQuick() {
            return type.equals("quick");
        }

        /** Asset path of the chapter's HTML. */
        public String asset() {
            return "notes/" + subject + "/" + (isQuick() ? "quick" : String.format("%02d", no)) + ".html";
        }
    }

    private final Map<String, List<Chapter>> bySubject = new LinkedHashMap<>();
    private final Map<String, Chapter> byKey = new LinkedHashMap<>();
    private static NotesIndex shared;

    /** The shipped index, read once; an empty index if the asset cannot be read. */
    public static synchronized NotesIndex get(android.content.Context c) {
        if (shared == null) {
            try (Reader r = new java.io.InputStreamReader(c.getAssets().open("notes/index.tsv"), java.nio.charset.StandardCharsets.UTF_8)) {
                shared = parse(r);
            } catch (IOException e) {
                shared = new NotesIndex();
            }
        }
        return shared;
    }

    public static NotesIndex parse(Reader in) throws IOException {
        NotesIndex n = new NotesIndex();
        BufferedReader r = new BufferedReader(in);
        String line;
        while ((line = r.readLine()) != null) {
            String[] f = line.split("\t", -1);
            if (f.length < 5) continue;
            try {
                String t = f.length > 5 ? nfc(f[5]) : "";
                List<String> topics = t.isEmpty() ? Collections.<String>emptyList()
                        : Collections.unmodifiableList(Arrays.asList(t.split(";")));
                Chapter c = new Chapter(f[0], f[1], Integer.parseInt(f[2]), f[3], f[4], topics, f.length > 6 ? f[6] : "");
                List<Chapter> l = n.bySubject.get(c.subject);
                if (l == null) n.bySubject.put(c.subject, l = new ArrayList<>());
                l.add(c);
                n.byKey.put(c.key, c);
            } catch (NumberFormatException e) {
                // skip a bad line
            }
        }
        return n;
    }

    static String nfc(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFC);
    }

    public List<String> subjects() {
        return new ArrayList<>(bySubject.keySet());
    }

    public List<Chapter> chapters(String code) {
        List<Chapter> l = bySubject.get(code);
        return l == null ? Collections.<Chapter>emptyList() : Collections.unmodifiableList(l);
    }

    public Chapter byKey(String key) {
        return byKey.get(key);
    }

    /**
     * Returns the chapter after {@code chapter} in the same subject; the quick reference comes last.
     *
     * @param chapter Chapter being read
     * @return The next chapter, or null after the last
     */
    public Chapter next(final Chapter chapter) {
        List<Chapter> subject = chapters(chapter.subject);
        int following = subject.indexOf(chapter) + 1;
        return following < subject.size() ? subject.get(following) : null;
    }

    /** The chapter that teaches {@code topic}, compared in NFC; null when none does. */
    public Chapter chapterFor(String code, String topic) {
        if (topic == null) return null;
        String t = nfc(topic);
        for (Chapter c : chapters(code)) if (c.topics.contains(t)) return c;
        return null;
    }

    /** TODO before reading, MID while under 90% read, DONE from 90%. */
    public static int state(Integer percentRead) {
        if (percentRead == null || percentRead <= 0) return TODO;
        return percentRead >= 90 ? DONE : MID;
    }
}
