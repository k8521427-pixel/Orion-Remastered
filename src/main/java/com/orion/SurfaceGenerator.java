package com.orion;

public final class SurfaceGenerator extends Generator {
    public static final int MIN_Y = 40;
    public static final int MAX_Y = 55;
    public static final int WORLD_BORDER_1_TILE = 400;
    public static final int WORLD_BORDER_2_TILE = 220;
    public static final int WORLD_BORDER_3_TILE = 70;
    private static final int DIRT_COUNT = 10;

    public SurfaceGenerator(World world) {
        super(world);
    }

    @Override
    public void generate() {
        double[] noise = PerlinNoise.getNoise(world.tilesX, 1, 6, 7, 0.5, 20);
        for (int x = 0; x < world.tilesX; x++) {
            double value = noise[x];
            value = value * (MAX_Y - MIN_Y) + MIN_Y;
            int dirt = 0;
            for (int y = (int) value; y < world.tilesY; y++) {
                if (y >= WORLD_BORDER_1_TILE) {
                    world.setWall(x, y, Wall.EARTH_BEDROCK_1);
                } else if (y >= WORLD_BORDER_2_TILE) {
                    world.setWall(x, y, Wall.EARTH_BEDROCK_2);
                    if (y >= WORLD_BORDER_1_TILE - 4 && Random.bool()) {
                        world.setWall(x, y, Wall.EARTH_BEDROCK_1);
                    }
                } else if (y >= WORLD_BORDER_3_TILE) {
                    world.setWall(x, y, Wall.EARTH_BEDROCK_3);
                    if (y >= WORLD_BORDER_2_TILE - 4 && Random.bool()) {
                        world.setWall(x, y, Wall.EARTH_BEDROCK_2);
                    }
                } else {
                    world.setWall(x, y, Wall.DIRT);
                    if (y >= WORLD_BORDER_3_TILE - 4 && Random.bool()) {
                        world.setWall(x, y, Wall.EARTH_BEDROCK_3);
                    }
                }
                if (dirt < DIRT_COUNT) {
                    dirt++;
                    world.setBlock(x, y, Block.DIRT);
                } else if (y == world.tilesY - 4) {
                    world.setBlock(x, y, Block.CORE);
                } else if (y >= world.tilesY - 7) {
                    world.setBlock(x, y, Block.BEDROCK);
                } else if (y == world.tilesY - 8 && Random.bool()) {
                    world.setBlock(x, y, Block.BEDROCK);
                } else {
                    world.setBlock(x, y, Block.STONE);
                }
            }
        }
    }
}
