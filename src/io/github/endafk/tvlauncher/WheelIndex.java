package io.github.endafk.tvlauncher;

/** Wrap-around index maths for the three-up app wheel. */
public final class WheelIndex {
    public static int next(int index, int count, int delta) {
        if (count <= 0) {
            return 0;
        }
        int i = index % count;
        if (i < 0) {
            i += count;
        }
        int d = delta % count;
        if (d < 0) {
            d += count;
        }
        return (i + d) % count;
    }

    private WheelIndex() {
    }
}
