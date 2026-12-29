package com.keelson.app.sched;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LadderTest {
    static final long TODAY = 20_000;

    @Test
    public void againComesBackTomorrow() {
        Ladder.Card c = Ladder.next(null, Rating.AGAIN, TODAY);
        assertEquals(0, c.step);
        assertEquals(TODAY + 1, c.dueDay);
        assertEquals(0, c.lapses);
    }

    @Test
    public void goodClimbsOneThreeSevenTwentyOneThenMastered() {
        Ladder.Card c = Ladder.next(null, Rating.AGAIN, TODAY);
        c = Ladder.next(c, Rating.GOOD, TODAY + 1);
        assertEquals(TODAY + 1 + 3, c.dueDay);
        c = Ladder.next(c, Rating.GOOD, TODAY + 4);
        assertEquals(TODAY + 4 + 7, c.dueDay);
        c = Ladder.next(c, Rating.GOOD, TODAY + 11);
        assertEquals(TODAY + 11 + 21, c.dueDay);
        assertFalse(c.mastered());
        c = Ladder.next(c, Rating.GOOD, TODAY + 32);
        assertTrue(c.mastered());
        assertFalse(c.isDue(TODAY + 10_000));
    }

    @Test
    public void hardComesBackInThreeDays() {
        Ladder.Card c = Ladder.next(null, Rating.AGAIN, TODAY);
        c = Ladder.next(c, Rating.HARD, TODAY + 1);
        assertEquals(TODAY + 1 + 3, c.dueDay);
        assertEquals(1, c.step);
    }

    @Test
    public void forgettingDropsToTheBottomAndCountsALapse() {
        Ladder.Card c = Ladder.next(null, Rating.AGAIN, TODAY);
        c = Ladder.next(c, Rating.GOOD, TODAY + 1);
        c = Ladder.next(c, Rating.AGAIN, TODAY + 4);
        assertEquals(0, c.step);
        assertEquals(TODAY + 5, c.dueDay);
        assertEquals(1, c.lapses);
    }

    @Test
    public void newCardKnownAlreadyWaitsSevenDays() {
        Ladder.Card c = Ladder.next(null, Rating.GOOD, TODAY);
        assertEquals(TODAY + 7, c.dueDay);
        assertEquals(7, Ladder.gapDays(null, Rating.GOOD));
        assertEquals(3, Ladder.gapDays(Ladder.next(null, Rating.AGAIN, TODAY), Rating.GOOD));
    }

    @Test
    public void encodeDecode() {
        Ladder.Card c = Ladder.next(Ladder.next(null, Rating.GOOD, TODAY), Rating.AGAIN, TODAY + 7);
        Ladder.Card d = Ladder.Card.decode(c.encode());
        assertEquals(c.step, d.step);
        assertEquals(c.dueDay, d.dueDay);
        assertEquals(c.lapses, d.lapses);
        assertNull(Ladder.Card.decode("x|y"));
    }
}
