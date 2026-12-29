package com.keelson.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ShadeTest {
    @Test
    public void modeDecidesAndSystemFollowsThePhone() {
        assertTrue(Shade.dark(Shade.DARK, false));
        assertFalse(Shade.dark(Shade.LIGHT, true));
        assertTrue(Shade.dark(Shade.SYSTEM, true));
        assertFalse(Shade.dark(Shade.SYSTEM, false));
        assertFalse(Shade.dark("anything else", false));
    }

    @Test
    public void flipTurnsLightSurfacesDarkAndDarkTextLight() {
        assertTrue(Shade.lightness(Shade.flip(0xFFFFFFFF)) < .2);
        assertTrue(Shade.lightness(Shade.flip(0xFFF1ECE3)) < .25);
        assertTrue(Shade.lightness(Shade.flip(0xFF3E3A34)) > .65);
    }

    @Test
    public void flipKeepsHueAndAlpha() {
        int red = Shade.flip(0xFFB83A1E);
        assertTrue(((red >> 16) & 0xFF) > ((red >> 8) & 0xFF));
        assertTrue(((red >> 16) & 0xFF) > (red & 0xFF));
        assertEquals(0x80, Shade.flip(0x80FFFFFF) >>> 24);
    }

    @Test
    public void rehueKeepsBrightnessSoContrastStaysTheSame() {
        int[] samples = {0xFF3B3FB6, 0xFFF7F4EE, 0xFF1C1B19, 0xFFA4A7F6, 0xFF141311, 0xFFECE8F9};
        for (int c : samples) {
            for (float hue : new float[] {20, 120, 186, 305}) {
                int r = Shade.rehue(c, hue, .8f);
                assertEquals(Shade.luminance(c), Shade.luminance(r), .004);
            }
        }
    }

    @Test
    public void rehueTurnsTheColourToTheNewHueAndKeepsAlpha() {
        int teal = Shade.rehue(0xFF3B3FB6, 186, 1f);
        int r = (teal >> 16) & 0xFF, g = (teal >> 8) & 0xFF, b = teal & 0xFF;
        assertTrue(g > r && b > r);
        assertEquals(186, Shade.hue(teal), 3);
        assertEquals(0x33, Shade.rehue(0x333B3FB6, 186, 1f) >>> 24);
    }
}
