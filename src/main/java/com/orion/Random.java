package com.orion;

public final class Random {
    private static final String CHARS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static int seed;

    private Random() {
    }

    public static void randomize() {
        Math.random();
        int count = (int) (Math.random() * 20 + 4);
        for (int i = 0; i < count; i++) {
            seed = (int) (Math.random() * 4294967295L);
        }
    }

    public static int nextInt(int min, int max) {
        seed = 214013 * seed + 2531011;
        return min + (seed ^ seed >> 15) % (max - min + 1);
    }

    public static double probability() {
        seed = 214013 * seed + 2531011;
        return (seed >>> 16) * 0.000015259021896696422 * 0.9999999999;
    }

    public static boolean bool() {
        return bool(0.5);
    }

    public static boolean bool(double p) {
        seed = 214013 * seed + 2531011;
        double value = (seed >>> 16) * 0.000015259021896696422 * 0.9999999999;
        return value < p;
    }

    public static double nextNumber(double min, double max) {
        seed = 214013 * seed + 2531011;
        return min + (seed >>> 16) * 0.000015259021896696422 * (max - min);
    }

    public static String nextString(int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(CHARS.charAt(nextInt(0, CHARS.length() - 1)));
        }
        return sb.toString();
    }
}
