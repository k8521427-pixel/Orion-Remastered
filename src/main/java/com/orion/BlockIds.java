package com.orion;

public final class BlockIds {
    public static final int CORE = 1;
    public static final int BEDROCK = 2;
    public static final int STONE = 4;
    public static final int DIRT = 14;
    public static final int GRASS = 18;
    public static final int TALL_GRASS = 19;
    public static final int ROSE = 20;
    public static final int TULPAN = 21;
    public static final int GELINEYA = 22;
    public static final int LETOCH = 23;
    public static final int FLOWER_SEEDLING = 24;
    public static final int RED_MUSHROOM = 25;
    public static final int TREE = 26;
    public static final int LEAVES = 28;

    private BlockIds() {
    }

    public static String textureName(int id) {
        return "block_" + id;
    }
}
