package io.github.endafk.tvlauncher;

public final class TimeGreetingTest {
    static void check(int h, String want) {
        String got = TimeGreeting.greeting(h);
        if (!want.equals(got)) {
            throw new AssertionError(h + ": " + got);
        }
    }

    public static void main(String[] args) {
        check(0, "Good night");
        check(4, "Good night");
        check(5, "Good morning");
        check(11, "Good morning");
        check(12, "Good afternoon");
        check(16, "Good afternoon");
        check(17, "Good evening");
        check(21, "Good evening");
        check(22, "Good night");
        check(23, "Good night");
        System.out.println("OK");
    }
}
