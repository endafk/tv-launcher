package io.github.endafk.tvlauncher;

public final class WheelIndexTest {
    static void check(int index, int count, int delta, int want) {
        int got = WheelIndex.next(index, count, delta);
        if (got != want) {
            throw new AssertionError(index + "/" + count + " " + delta + ": " + got + " != " + want);
        }
    }

    public static void main(String[] args) {
        check(0, 5, -1, 4);
        check(4, 5, 1, 0);
        check(2, 5, 3, 0);
        check(1, 3, 1, 2);
        check(0, 3, -1, 2);
        check(0, 0, 1, 0);
        System.out.println("OK");
    }
}
