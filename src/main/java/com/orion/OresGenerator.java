package com.orion;

public final class OresGenerator extends Generator {
    public static final int COAL_BEG_Y = 80;
    public static final int COAL_END_Y = 360;
    public static final int COAL_COUNT = 600;
    public static final int IRON_BEG_Y = 120;
    public static final int IRON_END_Y = 210;
    public static final int IRON_COUNT = 400;
    public static final int GOLD_BEG_Y = 200;
    public static final int GOLD_END_Y = 300;
    public static final int GOLD_COUNT = 400;
    public static final int DIAMOND_BEG_Y = 290;
    public static final int DIAMOND_END_Y = 400;
    public static final int DIAMOND_COUNT = 400;
    public static final int FIRE_IRON_BEG_Y = 390;
    public static final int FIRE_IRON_END_Y = 490;
    public static final int FIRE_IRON_COUNT = 400;

    public OresGenerator(World world) {
        super(world);
    }

    @Override
    public void generate() {
        addOres(COAL_BEG_Y, COAL_END_Y, COAL_COUNT, Block.COAL_ORE);
        addOres(IRON_BEG_Y, IRON_END_Y, IRON_COUNT, Block.IRON_ORE);
        addOres(GOLD_BEG_Y, GOLD_END_Y, GOLD_COUNT, Block.GOLD_ORE);
        addOres(DIAMOND_BEG_Y, DIAMOND_END_Y, DIAMOND_COUNT, Block.DIAMOND_ORE);
        addOres(FIRE_IRON_BEG_Y, FIRE_IRON_END_Y, FIRE_IRON_COUNT, Block.FIRE_IRON_ORE);
    }

    private void addOres(int begY, int endY, int count, Block ore) {
        int placed = 0;
        while (placed < count) {
            int x = Random.nextInt(0, world.tilesX);
            int y = Random.nextInt(begY, endY);
            int length = Random.nextInt(2, 5);
            for (int i = 0; i < length; i++) {
                int cx = x;
                int cy = y;
                if (i >= 1 && i < 7) {
                    cx += Random.nextInt(-1, 1);
                    cy += Random.nextInt(-1, 1);
                } else {
                    cx += Random.nextInt(-2, 2);
                    cy += Random.nextInt(-2, 2);
                }
                if (cx < 0 || cx >= world.tilesX || cy < 0 || cy >= world.tilesY) {
                    continue;
                }
                Tile tile = world.tiles[cx + cy * world.tilesX];
                if (tile.getBlockId() == Block.DIRT.id || tile.getBlockId() == Block.STONE.id
                    || ore == Block.FIRE_IRON_ORE && tile.getLiquidId() == 2) {
                    placed++;
                    world.setBlock(cx, cy, ore);
                } else if (i == 0) {
                    break;
                }
            }
        }
    }
}
