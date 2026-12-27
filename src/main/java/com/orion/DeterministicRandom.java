package com.orion;

public final class DeterministicRandom {
    private long seed;

    public DeterministicRandom(long seed) {
        this.seed = seed & 0xffffffffL;
    }

    private long nextSeed() {
        seed = (214013L * seed + 2531011L) & 0xffffffffL;
        return seed;
    }

    public float probability() {
        return ((nextSeed() >>> 16) & 0xffffL) / 65536f;
    }

    public boolean bool() {
        return probability() < 0.5f;
    }

    public int nextInt(int min, int max) {
        int value = (int) ((nextSeed() ^ (nextSeed() >>> 15)) & 0x7fffffffL);
        return min + Math.floorMod(value, max - min + 1);
    }
}
