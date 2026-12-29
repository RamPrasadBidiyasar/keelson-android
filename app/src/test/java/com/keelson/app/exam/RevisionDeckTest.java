package com.keelson.app.exam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.keelson.app.data.Bank;
import com.keelson.app.data.Format;
import com.keelson.app.data.Question;
import com.keelson.app.data.Questions;
import com.keelson.app.sched.Rating;
import com.keelson.app.store.Progress;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class RevisionDeckTest {
    static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    static final long NOW = LocalDate.of(2026, 12, 15).atTime(10, 0).atZone(IST).toInstant().toEpochMilli();
    static final long DAY = 86_400_000L;

    static Bank bank() {
        List<Question> all = new ArrayList<>();
        for (int i = 0; i < 40; i++) all.add(Questions.card("f" + i, "SQL"));
        for (int i = 0; i < 5; i++) all.add(Questions.practice("m" + i, "dbms", "SQL", 0));
        return Questions.bank(all);
    }

    static Progress fresh() {
        Progress p = new Progress();
        p.zone = IST;
        return p;
    }

    @Test
    public void newCardsUpToTheDailyAllowance() {
        List<Question> deck = RevisionDeck.today(bank(), fresh(), NOW);
        assertEquals(RevisionDeck.DAILY_NEW, deck.size());
        for (Question q : deck) assertEquals(Format.SHORT_ANSWER, q.format);
        assertEquals("f0", deck.get(0).id);
    }

    @Test
    public void dueCardsComeFirst() {
        Bank b = bank();
        Progress p = fresh();
        p.rate("f30", Rating.AGAIN, NOW - DAY);
        List<Question> deck = RevisionDeck.today(b, p, NOW);
        assertEquals("f30", deck.get(0).id);
    }

    @Test
    public void ratedNewCardsUseUpTodaysAllowance() {
        Bank b = bank();
        Progress p = fresh();
        for (Question q : RevisionDeck.today(b, p, NOW)) p.rate(q.id, Rating.GOOD, NOW);
        assertTrue(RevisionDeck.today(b, p, NOW).isEmpty());
        assertEquals(RevisionDeck.DAILY_NEW, RevisionDeck.today(b, p, NOW + DAY).size());
    }

    @Test
    public void wrongMcqsDueAreCountedApart() {
        Bank b = bank();
        Progress p = fresh();
        p.record(b.byId("m1"), 3, NOW - DAY, 0);
        p.record(b.byId("m2"), 3, NOW, 0);
        assertEquals(1, RevisionDeck.wrongMcqsDue(b, p, NOW));
    }

    @Test
    public void extraNewReturnsUnseenShortAnswerCards() {
        Bank b = bank();
        Progress p = fresh();
        for (Question q : RevisionDeck.today(b, p, NOW)) p.rate(q.id, Rating.GOOD, NOW);
        List<Question> more = RevisionDeck.extraNew(b, p, 10);
        assertEquals(10, more.size());
        assertEquals("f15", more.get(0).id);
    }
}
