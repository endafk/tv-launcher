package io.github.endafk.tvlauncher;

import java.util.Arrays;

public final class PaletteTest {
    static void eq(int[] a, int[] b, String what) {
        if (!Arrays.equals(a, b)) {
            throw new AssertionError(what + ": " + Arrays.toString(a) + " != " + Arrays.toString(b));
        }
    }

    static void check(boolean ok, String what) {
        if (!ok) {
            throw new AssertionError(what);
        }
    }

    public static void main(String[] args) {
        int[] base = Palette.baseline();
        eq(Palette.from(new int[0]), base, "empty");

        int[] grey = new int[64];
        Arrays.fill(grey, 0xFF808080);
        eq(Palette.from(grey), base, "grey");

        int[] red = new int[64];
        Arrays.fill(red, 0xFFE53935);
        int[] rp = Palette.from(red);
        int rh = Palette.hue(rp[0]);
        check(rh != -1 && (rh < 12 || rh > 348), "red hue " + rh);
        check(Palette.saturation(rp[0]) > 0.2f, "red sat " + Palette.saturation(rp[0]));

        int[] blue = new int[64];
        Arrays.fill(blue, 0xFF1E88E5);
        int bh = Palette.hue(Palette.from(blue)[0]);
        check(Math.abs(bh - 210) < 20, "blue hue " + bh);

        int[] mixed = new int[64];
        Arrays.fill(mixed, 0xFF808080);
        Arrays.fill(mixed, 0, 8, 0xFF2E7D32);
        int mh = Palette.hue(Palette.from(mixed)[0]);
        check(Math.abs(mh - 123) < 20, "mixed hue " + mh);

        eq(Palette.from(red), Palette.from(red), "deterministic");
        System.out.println("OK");
    }
}
