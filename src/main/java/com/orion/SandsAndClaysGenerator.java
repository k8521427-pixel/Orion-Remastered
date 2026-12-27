package com.orion;

public final class SandsAndClaysGenerator extends Generator {
    private static final int SAND_BEG_Y = 55;
    private static final int SAND_END_Y = 80;
    private static final int SAND_COUNT = 400;
    private static final int CLAY_BEG_Y = 55;
    private static final int CLAY_END_Y = 80;
    private static final int CLAY_COUNT = 400;

    public SandsAndClaysGenerator(World world) {
        super(world);
    }

    @Override
    public void generate() {
        addBlock(SAND_BEG_Y, SAND_END_Y, SAND_COUNT, Block.SAND);
        addBlock(CLAY_BEG_Y, CLAY_END_Y, CLAY_COUNT, Block.CLAY);
    }

    private void addBlock(int begY, int endY, int count, Block block) {
        int placed = 0;
        while (placed < count) {
            int x = Random.nextInt(0, world.tilesX);
            int y = Random.nextInt(begY, endY);
            int length = Random.nextInt(4, 12);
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
                if (tile.getBlockId() == Block.DIRT.id || tile.getBlockId() == Block.STONE.id) {
                    placed++;
                    world.setBlock(cx, cy, block);
                } else if (i == 0) {
                    break;
                }
            }
        }
    }
}
