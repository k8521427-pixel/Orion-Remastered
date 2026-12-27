package com.orion;

public final class Wall {
    public static final Wall[] WALLS = new Wall[256];

    public static Wall EARTH_BEDROCK_1;
    public static Wall EARTH_BEDROCK_2;
    public static Wall EARTH_BEDROCK_3;
    public static Wall STONE;
    public static Wall DIRT;
    public static Wall WOOD;
    public static Wall PLANKED;
    public static Wall BRICK;
    public static Wall STONE_BRICK;
    public static Wall GLASS;
    public static Wall MOSS_STONE_BRICK;
    public static Wall MYSTIC_STONE_BRICK;
    public static Wall OBSIDIAN;
    public static Wall GLASS_BLUE;
    public static Wall GLASS_RED;
    public static Wall WHITE_BRICK;
    public static Wall WOOD_PLANKS;
    public static Wall METAL;

    public final int id;
    public final int material;
    public float strength;
    public boolean opaque;
    public boolean bedrock;

    private Wall(int id, int material) {
        this.id = id;
        this.material = material;
        WALLS[id] = this;
    }

    public static void staticInit() {
        EARTH_BEDROCK_1 = new Wall(1, 2).unbreakable().opaque().bedrock();
        EARTH_BEDROCK_2 = new Wall(2, 2).unbreakable().opaque().bedrock();
        EARTH_BEDROCK_3 = new Wall(3, 2).unbreakable().opaque().bedrock();
        STONE = new Wall(4, 2).strength(2).opaque();
        DIRT = new Wall(5, 3).strength(1).opaque();
        WOOD = new Wall(6, 7).strength(1.5).opaque();
        PLANKED = new Wall(7, 7).strength(2).opaque();
        BRICK = new Wall(8, 2).strength(2).opaque();
        STONE_BRICK = new Wall(9, 2).strength(2).opaque();
        GLASS = new Wall(10, 9).strength(0.5);
        MOSS_STONE_BRICK = new Wall(11, 2).strength(2).opaque();
        MYSTIC_STONE_BRICK = new Wall(12, 2).strength(2).opaque();
        OBSIDIAN = new Wall(13, 1).strength(4).opaque();
        GLASS_BLUE = new Wall(14, 9).strength(0.5);
        GLASS_RED = new Wall(15, 9).strength(0.5);
        WHITE_BRICK = new Wall(16, 2).strength(2).opaque();
        WOOD_PLANKS = new Wall(17, 7).strength(1.5);
        METAL = new Wall(18, 11).strength(2).opaque();
    }

    public int getTextureIndex(int x, int y) {
        return Random.nextInt(0, 3);
    }

    private Wall unbreakable() {
        strength = Float.MAX_VALUE;
        return this;
    }

    private Wall opaque() {
        opaque = true;
        return this;
    }

    private Wall strength(double value) {
        this.strength = (float) value;
        return this;
    }

    private Wall bedrock() {
        bedrock = true;
        return this;
    }

    static {
        staticInit();
    }
}

