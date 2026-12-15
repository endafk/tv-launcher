package io.github.endafk.tvlauncher;

/** Time-of-day greeting, independent of Android so it can be unit-tested. */
public final class TimeGreeting {
    public static String greeting(int hour) {
        int h = ((hour % 24) + 24) % 24;
        if (h >= 5 && h < 12) {
            return "Good morning";
        }
        if (h >= 12 && h < 17) {
            return "Good afternoon";
        }
        if (h >= 17 && h < 22) {
            return "Good evening";
        }
        return "Good night";
    }

    private TimeGreeting() {
    }
}
