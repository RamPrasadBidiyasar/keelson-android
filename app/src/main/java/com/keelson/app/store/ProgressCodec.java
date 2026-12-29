package com.keelson.app.store;

import com.keelson.app.exam.MockSession;
import com.keelson.app.sched.Ladder;
import java.time.LocalDate;
import java.util.Map;

/**
 * Line format, one record per line: {@code kind<TAB>key<TAB>value}. Kinds: a attempt, r revision card, d day,
 * m mock, p notes chapter read (percent), s setting. Unknown or broken lines are skipped, so a damaged file loses only those records.
 */
public final class ProgressCodec {
    private ProgressCodec() {}

    public static String encode(Progress p) {
        StringBuilder b = new StringBuilder(64 * (p.attempts.size() + p.revision.size() + 32));
        b.append("v\t1\t1\n");
        for (Map.Entry<String, Progress.Attempt> e : p.attempts.entrySet()) {
            Progress.Attempt a = e.getValue();
            line(b, "a", e.getKey(), a.tries + "," + a.right + "," + a.last + "," + a.at + "," + (a.lastRight ? 1 : 0));
        }
        for (Map.Entry<String, Ladder.Card> e : p.revision.entrySet()) line(b, "r", e.getKey(), e.getValue().encode());
        for (Map.Entry<Long, Progress.Day> e : p.days.entrySet()) {
            Progress.Day d = e.getValue();
            line(b, "d", String.valueOf(e.getKey()), d.done + "," + d.right + "," + d.xp + "," + d.secs + "," + d.newCards + "," + d.goal);
        }
        for (Map.Entry<String, MockSession> e : p.mocks.entrySet()) line(b, "m", e.getKey(), e.getValue().encode());
        for (Map.Entry<String, Integer> e : p.noteRead.entrySet()) line(b, "p", e.getKey(), String.valueOf(e.getValue()));
        line(b, "s", "goal", String.valueOf(p.goal));
        line(b, "s", "goalCustom", p.goalCustom ? "1" : "0");
        line(b, "s", "remind", p.remind ? "1" : "0");
        StringBuilder at = new StringBuilder();
        for (int t : p.remindAt) at.append(at.length() > 0 ? "," : "").append(t);
        line(b, "s", "remindAt", at.toString());
        line(b, "s", "lastSubject", p.lastSubject);
        line(b, "s", "lastTopic", p.lastTopic);
        line(b, "s", "lastNote", p.lastNote);
        line(b, "s", "lastNoteAt", String.valueOf(p.lastNoteAt));
        line(b, "s", "lastWasNote", p.lastWasNote ? "1" : "0");
        line(b, "s", "theme", p.theme);
        line(b, "s", "colours", p.colours);
        line(b, "s", "themeAsked", p.themeAsked ? "1" : "0");
        line(b, "s", "noteSize", String.valueOf(p.noteSize));
        line(b, "s", "mockMode", p.mockMode);
        line(b, "s", "examDate", p.examDate.toString());
        line(b, "s", "exam", p.exam);
        line(b, "s", "examDateSet", p.examDateSet ? "1" : "0");
        line(b, "s", "guidesSeen", String.join(",", p.guidesSeen));
        return b.toString();
    }

    private static void line(StringBuilder b, String kind, String key, String value) {
        b.append(kind).append('\t').append(clean(key)).append('\t').append(clean(value)).append('\n');
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
    }

    public static Progress decode(String text) {
        Progress p = new Progress();
        if (text == null) return p;
        for (String line : text.split("\n")) {
            String[] f = line.split("\t", -1);
            if (f.length != 3) continue;
            try {
                read(p, f[0], f[1], f[2]);
            } catch (RuntimeException ignored) {
                // A broken record is dropped; the rest of the file still loads.
            }
        }
        return p;
    }

    private static void read(Progress p, String kind, String key, String v) {
        switch (kind) {
            case "a": {
                String[] x = v.split(",");
                Progress.Attempt a = new Progress.Attempt();
                a.tries = Integer.parseInt(x[0]);
                a.right = Integer.parseInt(x[1]);
                a.last = Integer.parseInt(x[2]);
                a.at = Long.parseLong(x[3]);
                a.lastRight = x.length > 4 ? "1".equals(x[4]) : a.right > 0;
                p.attempts.put(key, a);
                break;
            }
            case "r": {
                Ladder.Card c = Ladder.Card.decode(v);
                if (c != null) p.revision.put(key, c);
                break;
            }
            case "d": {
                String[] x = v.split(",");
                Progress.Day d = new Progress.Day();
                d.done = Integer.parseInt(x[0]);
                d.right = Integer.parseInt(x[1]);
                d.xp = Integer.parseInt(x[2]);
                d.secs = Integer.parseInt(x[3]);
                if (x.length > 4) d.newCards = Integer.parseInt(x[4]);
                if (x.length > 5) d.goal = Integer.parseInt(x[5]);
                p.days.put(Long.parseLong(key), d);
                break;
            }
            case "m": {
                MockSession m = MockSession.decode(v);
                if (m != null) p.mocks.put(key, m);
                break;
            }
            case "p":
                p.noteRead.put(key, Integer.parseInt(v));
                break;
            case "s":
                setting(p, key, v);
                break;
            default:
                break;
        }
    }

    private static void setting(Progress p, String key, String v) {
        switch (key) {
            case "goal": p.goal = Integer.parseInt(v); break;
            case "goalCustom": p.goalCustom = "1".equals(v); break;
            case "remind": p.remind = "1".equals(v); break;
            case "remindAt": {
                java.util.List<Integer> ts = new java.util.ArrayList<>();
                for (String x : v.split(",")) if (!x.trim().isEmpty()) ts.add(Integer.parseInt(x.trim()));
                int[] arr = new int[ts.size()];
                for (int i = 0; i < arr.length; i++) arr[i] = ts.get(i);
                p.remindAt = Progress.cleanTimes(arr);
                break;
            }
            case "lastSubject": p.lastSubject = v; break;
            case "lastTopic": p.lastTopic = v; break;
            case "lastNote": p.lastNote = v; break;
            case "theme": p.theme = v; break;
            case "colours": p.colours = v; break;
            case "themeAsked": p.themeAsked = "1".equals(v); break;
            case "lastWasNote": p.lastWasNote = "1".equals(v); break;
            case "lastNoteAt": p.lastNoteAt = Math.max(0f, Math.min(1f, Float.parseFloat(v))); break;
            case "noteSize": p.noteSize = Math.max(0, Math.min(2, Integer.parseInt(v))); break;
            case "mockMode": p.mockMode = v; break;
            case "examDate": p.examDate = LocalDate.parse(v); break;
            case "exam": p.exam = v; break;
            case "examDateSet": p.examDateSet = "1".equals(v); break;
            case "guidesSeen": {
                for (String name : v.split(",")) if (!name.isEmpty()) p.guidesSeen.add(name);
                break;
            }
            default: break;
        }
    }
}
