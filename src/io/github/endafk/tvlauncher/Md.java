package io.github.endafk.tvlauncher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.widget.TextView;

/** Material 3 dark tokens and a wallpaper-sampled palette. */
public final class Md {
    // M3 dark baseline.
    static final int SURFACE_CONTAINER_LOWEST = 0xFF0F0D13;
    static final int SURFACE_CONTAINER = 0xFF211F26;
    static final int SURFACE_CONTAINER_HIGH = 0xFF2B2930;
    static final int SURFACE_CONTAINER_HIGHEST = 0xFF36343B;
    static final int ON_SURFACE = 0xFFE6E0E9;
    static final int ON_SURFACE_VARIANT = 0xFFCAC4D0;
    static final int OUTLINE_VARIANT = 0xFF49454F;

    static int PRIMARY = 0xFFD0BCFF;
    static int PRIMARY_CONTAINER = 0xFF4F378B;
    static int TERTIARY = 0xFFEFB8C8;
    static int SECONDARY_CONTAINER = 0xFF4A4458;
    static int ON_SECONDARY_CONTAINER = 0xFFE8DEF8;

    static final float RADIUS_M = 16f;
    static final float RADIUS_L = 28f;

    static final Typeface LIGHT = Typeface.create("sans-serif-light", Typeface.NORMAL);
    static final Typeface REGULAR = Typeface.create("sans-serif", Typeface.NORMAL);
    static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    static void useWallpaper(Bitmap wallpaper) {
        if (wallpaper == null) {
            return;
        }
        int w = Math.max(1, wallpaper.getWidth() / 24);
        int h = Math.max(1, wallpaper.getHeight() / 24);
        Bitmap small = Bitmap.createScaledBitmap(wallpaper, w, h, false);
        int[] pixels = new int[w * h];
        small.getPixels(pixels, 0, w, 0, 0, w, h);
        if (small != wallpaper) {
            small.recycle();
        }
        int[] palette = Palette.from(pixels);
        PRIMARY = palette[0];
        PRIMARY_CONTAINER = palette[1];
        TERTIARY = palette[3];
        SECONDARY_CONTAINER = palette[4];
        ON_SECONDARY_CONTAINER = palette[5];
    }

    static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static float dpf(Context context, float value) {
        return value * context.getResources().getDisplayMetrics().density;
    }

    static int withAlpha(int color, float alpha) {
        int a = Math.round(255f * Math.max(0f, Math.min(1f, alpha)));
        return (a << 24) | (color & 0x00FFFFFF);
    }

    /** M3 label-large. */
    static void label(TextView tv) {
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tv.setTypeface(MEDIUM);
        tv.setLetterSpacing(0.08f);
        tv.setTextColor(ON_SURFACE_VARIANT);
    }

    private Md() {
    }
}
