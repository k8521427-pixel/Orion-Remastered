package com.orion;

/** Port of orion.worlds.generators.earth.LakesGenerator: water lakes in surface depressions. */
public final class LakesGenerator extends Generator {
    private static final double CHANCE_ADD_LAKE = 0.1;

    public LakesGenerator(World world) {
        super(world);
    }

    @Override
    public void generate() {
        int lakeStart = -1;
        int topY = 0;
        int bottomY = 0;
        for (int x = 0; x < world.tilesX; x++) {
            int surfaceY = -1;
            for (int y = 40; y <= 55; y++) {
                Tile tile = world.tiles[x + y * world.tilesX];
                if (tile.getBlockId() == Block.DIRT.id) {
                    Tile above = world.tiles[x + (y - 1) * world.tilesX];
                    if (above.getBlockId() == 0 && above.getWallId() == 0) {
                        surfaceY = y;
                        break;
                    }
                }
            }
            if (surfaceY == -1) {
                continue;
            }
            if (lakeStart == -1) {
                if (Random.probability() < CHANCE_ADD_LAKE) {
                    lakeStart = x;
                    topY = surfaceY;
                    bottomY = surfaceY;
                }
            } else {
                if (surfaceY > bottomY) {
                    bottomY = surfaceY;
                }
                if (x - lakeStart >= 8 && surfaceY <= topY && bottomY - topY > 3) {
                    for (int lx = lakeStart; lx <= x; lx++) {
                        for (int ly = topY; ly <= bottomY; ly++) {
                            Tile tile = world.tiles[lx + ly * world.tilesX];
                            if (tile.getBlockId() != 0) {
                                for (int sy = ly; sy < ly + 3; sy++) {
                                    int id = world.tiles[lx + sy * world.tilesX].getBlockId();
                                    if (!(id == 0 || id == Block.DIRT.id || id == Block.STONE.id)) {
                                        break;
                                    }
                                    world.setBlock(lx, sy, Block.SAND);
                                }
                                for (int sy = ly + 3; sy < ly + 5; sy++) {
                                    int id = world.tiles[lx + sy * world.tilesX].getBlockId();
                                    if (!(id == 0 || id == Block.DIRT.id || id == Block.STONE.id)) {
                                        break;
                                    }
                                    world.setBlock(lx, sy, Block.CLAY);
                                }
                                break;
                            }
                            world.setLiquid(lx, ly, 1);
                        }
                    }
                }
                if (x - lakeStart > 30 || surfaceY <= topY) {
                    lakeStart = -1;
                }
            }
        }
        ensureSurfacePond();
    }

    /** Every world gets at least one pond with water on the surface. */
    private void ensureSurfacePond() {
        for (int x = 0; x < world.tilesX; x++) {
            for (int y = 35; y <= 60; y++) {
                if (world.tiles[x + y * world.tilesX].getLiquidId() == Liquids.WATER_ID) {
                    return;
                }
            }
        }
        int centerX = Math.max(12, Math.min(world.tilesX - 12, world.spawnPlayerX + 35));
        int surfaceY = -1;
        for (int y = 35; y <= 60 && surfaceY == -1; y++) {
            if (world.tiles[centerX + y * world.tilesX].getBlockId() != 0) {
                surfaceY = y;
            }
        }
        if (surfaceY == -1) {
            surfaceY = 46;
        }
        for (int dx = -6; dx <= 6; dx++) {
            int x = centerX + dx;
            int depth = dx >= -4 && dx <= 4 ? 3 : 2;
            for (int dy = 0; dy < depth; dy++) {
                Tile tile = world.tiles[x + (surfaceY + dy) * world.tilesX];
                tile.setBlockId(0);
                tile.setBlockData(0);
                world.setLiquid(x, surfaceY + dy, 1);
            }
            world.setBlock(x, surfaceY + depth, Block.SAND);
            world.setBlock(x, surfaceY + depth + 1, Block.CLAY);
        }
    }
}
