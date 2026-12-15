package io.github.endafk.tvlauncher;

/**
 * Pure-Java dynamic Material You palette. Picks the dominant saturated hue of
 * the wallpaper and derives the dark-theme primary/tertiary roles from it. No
 * Android dependencies, so it is unit-testable on a plain JVM.
 */
public final class Palette {
    private static final int[] BASELINE = {
            0xFFD0BCFF, // primary
            0xFF4F378B, // primary container
            0xFFEADDFF, // on primary container
            0xFFEFB8C8, // tertiary
            0xFF4A4458, // secondary container
            0xFFE8DEF8  // on secondary container
    };

    public static int[] baseline() {
        return BASELINE.clone();
    }

    /** Returns {primary, primaryContainer, onPrimaryContainer, tertiary,
     *  secondaryContainer, onSecondaryContainer}. */
    public static int[] from(int[] pixels) {
        float[] score = new float[30];
        for (int color : pixels) {
            if ((color >>> 24) == 0) {
                continue;
            }
            float[] hsl = toHsl(color);
            float h = hsl[0];
            float s = hsl[1];
            float l = hsl[2];
            if (s < 0.12f || l < 0.06f || l > 0.97f) {
                continue;
            }
            int bucket = ((int) (h / 12f)) % 30;
            score[bucket] += s * (1f - Math.abs(l - 0.5f) * 1.2f);
        }

        int best = -1;
        float bestScore = 0.02f;
        for (int i = 0; i < score.length; i++) {
            if (score[i] > bestScore) {
                bestScore = score[i];
                best = i;
            }
        }
        if (best < 0) {
            return baseline();
        }

        float h = best * 12f + 6f;
        return new int[]{
                hsl(h, 0.55f, 0.80f),
                hsl(h, 0.40f, 0.30f),
                hsl(h, 0.50f, 0.92f),
                hsl((h + 90f) % 360f, 0.35f, 0.80f),
                hsl((h + 30f) % 360f, 0.20f, 0.30f),
                hsl((h + 30f) % 360f, 0.15f, 0.92f)
        };
    }

    static float[] toHsl(int color) {
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float l = (max + min) / 2f;
        float h = 0f;
        float s = 0f;
        if (max != min) {
            float d = max - min;
            s = l > 0.5f ? d / (2f - max - min) : d / (max + min);
            if (max == r) {
                h = (g - b) / d + (g < b ? 6f : 0f);
            } else if (max == g) {
                h = (b - r) / d + 2f;
            } else {
                h = (r - g) / d + 4f;
            }
            h *= 60f;
        }
        return new float[]{h, s, l};
    }

    public static int hue(int color) {
        float[] hsl = toHsl(color);
        if (hsl[1] < 0.001f) {
            return -1;
        }
        return Math.round(hsl[0]) % 360;
    }

    public static float saturation(int color) {
        return toHsl(color)[1];
    }

    static int hsl(float hue, float sat, float light) {
        float h = ((hue % 360f) + 360f) % 360f;
        float c = (1f - Math.abs(2f * light - 1f)) * sat;
        float x = c * (1f - Math.abs((h / 60f) % 2f - 1f));
        float m = light - c / 2f;
        float r = 0f;
        float g = 0f;
        float b = 0f;
        if (h < 60f) {
            r = c;
            g = x;
        } else if (h < 120f) {
            r = x;
            g = c;
        } else if (h < 180f) {
            g = c;
            b = x;
        } else if (h < 240f) {
            g = x;
            b = c;
        } else if (h < 300f) {
            r = x;
            b = c;
        } else {
            r = c;
            b = x;
        }
        return 0xFF000000
                | (Math.round((r + m) * 255f) << 16)
                | (Math.round((g + m) * 255f) << 8)
                | Math.round((b + m) * 255f);
    }

    private Palette() {
    }
}
