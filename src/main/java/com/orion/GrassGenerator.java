package com.orion;

public final class GrassGenerator extends Generator {
    public GrassGenerator(World world) {
        super(world);
    }

    @Override
    public void generate() {
        for (int x = 0; x < world.tilesX; x++) {
            for (int y = 40; y <= 65; y++) {
                Tile tile = world.tiles[x + y * world.tilesX];
                if (tile.getLiquidId() != 0 || tile.getBlockId() != Block.DIRT.id) {
                    continue;
                }
                if (world.hasHardBlock(x, y - 1)) {
                    break;
                }
                world.setBlock(x, y, Block.GRASS);
                if (world.hasEmptyBlock(x, y - 1) && world.hasEmptyWall(x, y - 1)) {
                    if (Random.probability() < 0.08) {
                        if (Random.bool()) {
                            world.setBlock(x, y - 1, Block.ROSE);
                        } else {
                            world.setBlock(x, y - 1, Block.TULPAN);
                        }
                    } else if (Random.probability() < 0.06) {
                        if (world.hasEmptyBlock(x, y - 2)) {
                            world.setBlock(x, y - 1, Block.TREE_SEEDLING, Random.nextInt(1, 3));
                        }
                    } else if (!world.hasOpaqueWall(x, y - 1)) {
                        world.setBlock(x, y - 1, Block.TALL_GRASS);
                    }
                }
                break;
            }
        }
    }
}
