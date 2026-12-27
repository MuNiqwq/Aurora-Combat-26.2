package dev.codex.middleclickpearl.config;

public final class RandomIntervals {
    private RandomIntervals() { }
    public static int sample(int min, int max) {
        return min >= max ? min : java.util.concurrent.ThreadLocalRandom.current().nextInt(min, max + 1);
    }
}
