package com.keelson.app.ui;

/**
 * The colour themes. Each one re-tints the whole app: the paper, cards, lines and text greys take the theme's
 * neutral hue, and the main colour (buttons, tabs, the navy card) takes its brand hue. Green, red and saffron keep
 * their colours in every theme, because they mean right, wrong and streak. Brightness never changes, so contrast
 * stays as designed for the original indigo theme. Plain Java, no Android.
 */
public final class Themes {
    private Themes() {}

    public static final String INDIGO = "indigo";

    public static final class Theme {
        public final String id, name;
        final float neutralHue, neutralSat, brandHue, brandSat, brandSatDark;

        /** brandSatDark: the dark theme's light main colours need less saturation, or greens and blues glow. */
        Theme(String id, String name, float neutralHue, float neutralSat, float brandHue, float brandSat, float brandSatDark) {
            this.id = id; this.name = name; this.neutralHue = neutralHue; this.neutralSat = neutralSat;
            this.brandHue = brandHue; this.brandSat = brandSat; this.brandSatDark = brandSatDark;
        }
    }

    /** The first is the original design, left untouched; a new learner starts with teal (see Progress.colours). */
    public static final Theme[] ALL = {
            new Theme(INDIGO, "Indigo", 0, 1, 0, 1, 1),
            new Theme("teal", "Sea", 175, .55f, 187, 1.5f, .45f),
            new Theme("plum", "Plum", 325, .45f, 312, .95f, .62f),
            new Theme("slate", "Slate", 215, .45f, 213, 1f, .55f),
            new Theme("clay", "Clay", 28, 1.15f, 22, 1.15f, .55f),
    };

    public static Theme of(String id) {
        for (Theme t : ALL) if (t.id.equals(id)) return t;
        return ALL[0];
    }

    /** A paper, card, line or text-grey colour, in the theme's tint. */
    public static int neutral(String id, int argb) {
        Theme t = of(id);
        return t == ALL[0] ? argb : Shade.rehue(argb, t.neutralHue, t.neutralSat);
    }

    /** A shade of the main colour from the light palette, in the theme's hue. */
    public static int brand(String id, int argb) {
        return brand(id, argb, false);
    }

    /** A shade of the main colour from the light or dark palette, in the theme's hue. */
    public static int brand(String id, int argb, boolean dark) {
        Theme t = of(id);
        if (t == ALL[0]) return argb;
        float sat = dark ? t.brandSatDark : t.brandSat;
        // Extra saturation only for the deep shades (buttons, tabs, cards); pale tints keep the original softness.
        if (Shade.luminance(argb) > .35) sat = Math.min(sat, .6f);
        return Shade.rehue(argb, t.brandHue, sat);
    }
}
