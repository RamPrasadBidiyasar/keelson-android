package com.keelson.app.ui;

/** Light or dark: which one to use, and a dark version of a light-theme colour. Plain Java, no Android. */
public final class Shade {
    private Shade() {}

    /** The theme setting: follow the phone, always light, always dark. */
    public static final String SYSTEM = "system", LIGHT = "light", DARK = "dark";

    public static boolean dark(String mode, boolean systemNight) {
        if (DARK.equals(mode)) return true;
        if (SYSTEM.equals(mode)) return systemNight;
        return false;
    }

    /**
     * The dark-theme version of a colour picked for the light theme: same hue and alpha, lightness turned over into
     * 0.10–0.90 (white paper becomes a near-black surface, dark ink becomes light), saturation eased a little so
     * tinted backgrounds do not glow.
     */
    public static int flip(int argb) {
        float[] hsl = toHsl(argb);
        float nl = .10f + .80f * (1 - hsl[2]);
        float ns = hsl[1] * .85f;
        return (argb & 0xFF000000) | hsl(hsl[0], ns, nl);
    }

    /**
     * The same colour in another hue: hue set to {@code hueDeg}, saturation times {@code satScale}, and lightness
     * chosen so its brightness (relative luminance) stays as it was. Text and backgrounds tuned for contrast in one
     * hue therefore keep that contrast in any other.
     */
    public static int rehue(int argb, float hueDeg, float satScale) {
        float[] hsl = toHsl(argb);
        float h = ((hueDeg % 360) + 360) % 360 / 360f, s = Math.min(1f, hsl[1] * satScale);
        double target = luminance(argb);
        float lo = 0, hi = 1;
        for (int i = 0; i < 24; i++) {
            float mid = (lo + hi) / 2;
            if (luminance(hsl(h, s, mid)) < target) lo = mid; else hi = mid;
        }
        int a = hsl(h, s, lo), b = hsl(h, s, hi);
        return (argb & 0xFF000000) | (Math.abs(luminance(a) - target) <= Math.abs(luminance(b) - target) ? a : b);
    }

    /** Relative luminance (WCAG), 0–1, ignoring alpha. */
    public static double luminance(int argb) {
        return .2126 * lin((argb >> 16) & 0xFF) + .7152 * lin((argb >> 8) & 0xFF) + .0722 * lin(argb & 0xFF);
    }

    /** Hue in degrees, 0–360. */
    public static float hue(int argb) {
        return toHsl(argb)[0] * 360;
    }

    private static double lin(int v) {
        double c = v / 255.0;
        return c <= .04045 ? c / 12.92 : Math.pow((c + .055) / 1.055, 2.4);
    }

    private static float[] toHsl(int argb) {
        float r = ((argb >> 16) & 0xFF) / 255f, g = ((argb >> 8) & 0xFF) / 255f, b = (argb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        float l = (max + min) / 2, h = 0, s = 0;
        if (max != min) {
            float d = max - min;
            s = l > .5f ? d / (2 - max - min) : d / (max + min);
            if (max == r) h = (g - b) / d + (g < b ? 6 : 0);
            else if (max == g) h = (b - r) / d + 2;
            else h = (r - g) / d + 4;
            h /= 6;
        }
        return new float[] {h, s, l};
    }

    /** HSL lightness, 0–1. */
    public static double lightness(int argb) {
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        return (Math.max(r, Math.max(g, b)) + Math.min(r, Math.min(g, b))) / 510.0;
    }

    private static int hsl(float h, float s, float l) {
        if (s == 0) {
            int v = Math.round(l * 255);
            return v << 16 | v << 8 | v;
        }
        float q = l < .5f ? l * (1 + s) : l + s - l * s, p = 2 * l - q;
        int r = Math.round(hue(p, q, h + 1 / 3f) * 255), g = Math.round(hue(p, q, h) * 255), b = Math.round(hue(p, q, h - 1 / 3f) * 255);
        return r << 16 | g << 8 | b;
    }

    private static float hue(float p, float q, float t) {
        if (t < 0) t += 1;
        if (t > 1) t -= 1;
        if (t < 1 / 6f) return p + (q - p) * 6 * t;
        if (t < 1 / 2f) return q;
        if (t < 2 / 3f) return p + (q - p) * (2 / 3f - t) * 6;
        return p;
    }
}
