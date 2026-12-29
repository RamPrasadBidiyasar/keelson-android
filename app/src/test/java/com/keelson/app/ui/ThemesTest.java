package com.keelson.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ThemesTest {
    @Test
    public void theDefaultThemeLeavesEveryColourAsDesigned() {
        assertEquals(Themes.INDIGO, Themes.ALL[0].id);
        for (int c : new int[] {0xFF3B3FB6, 0xFFF7F4EE, 0xFF1C1B19, 0xFFB9BBEA}) {
            assertEquals(c, Themes.brand(Themes.INDIGO, c));
            assertEquals(c, Themes.neutral(Themes.INDIGO, c));
        }
    }

    @Test
    public void anUnknownOrMissingThemeFallsBackToTheDefault() {
        assertEquals(Themes.INDIGO, Themes.of("no such theme").id);
        assertEquals(Themes.INDIGO, Themes.of(null).id);
        assertEquals(0xFF3B3FB6, Themes.brand("no such theme", 0xFF3B3FB6));
    }

    @Test
    public void otherThemesTintBothTheMainColourAndThePaper() {
        for (int i = 1; i < Themes.ALL.length; i++) {
            String id = Themes.ALL[i].id;
            assertNotEquals(id, 0xFF3B3FB6, Themes.brand(id, 0xFF3B3FB6));
            assertNotEquals(id, 0xFFF7F4EE, Themes.neutral(id, 0xFFF7F4EE));
            assertEquals(id, Shade.luminance(0xFF3B3FB6), Shade.luminance(Themes.brand(id, 0xFF3B3FB6)), .004);
        }
    }

    @Test
    public void everyThemeHasAUniqueIdAndAHindiName() {
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (Themes.Theme t : Themes.ALL) {
            assertTrue(ids.add(t.id));
            assertTrue(t.name.length() > 0);
        }
        assertTrue(Themes.ALL.length >= 4);
    }

    @Test
    public void darkModeMainColourIsNeverNeon() {
        for (Themes.Theme t : Themes.ALL) {
            int c = Themes.brand(t.id, 0xFFA4A7F6, true);
            int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
            int chroma = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
            assertTrue(t.id + " chroma " + chroma, chroma <= 0x52);
        }
    }

    @Test
    public void mainColourStandsApartFromTheGreysInLightMode() {
        for (Themes.Theme t : Themes.ALL) {
            int c = Themes.brand(t.id, 0xFF3B3FB6);
            int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
            int chroma = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
            assertTrue(t.id + " chroma " + chroma, chroma >= 0x50); // greys are under 0x20; the old muted teal was 0x3E
        }
    }

    @Test
    public void paleTintsStayAsSoftAsTheOriginalLavender() {
        for (Themes.Theme t : Themes.ALL) {
            for (int pale : new int[] {0xFFF3F2FD, 0xFFECE8F9, 0xFFC9CBF2}) {
                int c = Themes.brand(t.id, pale);
                int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
                int chroma = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
                int r0 = (pale >> 16) & 0xFF, g0 = (pale >> 8) & 0xFF, b0 = pale & 0xFF;
                int chroma0 = Math.max(r0, Math.max(g0, b0)) - Math.min(r0, Math.min(g0, b0));
                assertTrue(t.id + " " + Integer.toHexString(pale) + " chroma " + chroma, chroma <= chroma0 + 4);
            }
        }
    }
}
