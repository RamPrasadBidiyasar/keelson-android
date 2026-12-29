package com.keelson.app.exam;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.keelson.app.data.Bank;
import com.keelson.app.data.Question;
import com.keelson.app.data.Questions;
import com.keelson.app.store.Progress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class WeakestTest {
    private static Question q(final String id, final String subject, final String topic) {
        return Questions.practice(id, subject, topic, 0);
    }

    @Test
    public void picksLowestAccuracyWithEnoughAttempts() {
        List<Question> all = new ArrayList<>();
        for (int i = 0; i < 10; i++) all.add(q("a" + i, "dbms", "SQL"));
        for (int i = 0; i < 10; i++) all.add(q("b" + i, "net", "OSI"));
        for (int i = 0; i < 10; i++) all.add(q("c" + i, "sad", "Testing"));
        Bank bank = Questions.bank(all);
        Progress p = new Progress();
        for (int i = 0; i < 6; i++) p.record(all.get(i), i < 2 ? 0 : 1, 0, 0);
        for (int i = 10; i < 16; i++) p.record(all.get(i), i < 15 ? 0 : 1, 0, 0);
        p.record(all.get(20), 1, 0, 0);
        assertArrayEquals(new String[]{"dbms", "SQL", "33%", "10"}, Weakest.topic(bank, p, 5));
    }

    @Test
    public void nullWhenNoData() {
        Bank bank = Questions.bank(Arrays.asList(q("a", "dbms", "x")));
        assertNull(Weakest.topic(bank, new Progress(), 5));
    }

    @Test
    public void coverageCountsAttemptedMcqs() {
        Bank bank = Questions.bank(Arrays.asList(q("a", "dbms", "x"), q("b", "dbms", "x"), q("c", "dbms", "x"), q("d", "dbms", "x"),
                Questions.card("s", "x")));
        Progress p = new Progress();
        assertEquals(0, Weakest.coverage(bank, p));
        p.record(bank.byId("a"), 1, 0, 0);
        assertEquals(25, Weakest.coverage(bank, p));
    }
}
