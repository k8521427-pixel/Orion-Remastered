package com.orion;

/** Port of orion.worlds.generators.earth.TreesGenerator: small, medium and big trees on the surface. */
public final class TreesGenerator extends Generator {
    public int lastTreeX;
    public int lastTreeY;
    public int lastTreeWidth;
    public int lastTreeHeight;

    public TreesGenerator(World world) {
        super(world);
    }

    @Override
    public void generate() {
        int x = 0;
        while (x < world.tilesX) {
            int surfaceY = -1;
            for (int y = 40; y <= 58; y++) {
                if (world.tiles[x + y * world.tilesX].getBlockId() == Block.DIRT.id) {
                    surfaceY = y;
                    break;
                }
            }
            if (surfaceY != -1 && !Random.bool()) {
                if (world.onlyEmptyWalls(x, surfaceY - 3, 1, 3)) {
                    int kind = Random.nextInt(0, 2);
                    if (kind == 0 && tryAddSmallTree(x, surfaceY)) {
                        x += 4;
                    } else if (kind == 1 && tryAddMediumTree(x, surfaceY)) {
                        x += 5;
                    } else if (kind == 2 && tryAddBigTree(x, surfaceY)) {
                        x += 7;
                    }
                }
            }
            x++;
        }
    }

    public boolean tryAddSmallTree(int x, int y) {
        int height = Random.nextInt(7, 10);
        lastTreeX = x - 3;
        lastTreeY = y - height - 3;
        lastTreeWidth = 7;
        lastTreeHeight = height + 3;
        boolean hasLiquids = world.hasLiquids(x - 1, y - 1, 3, 1);
        boolean hasLeaves = world.hasBlocks(lastTreeX - 1, lastTreeY, 1, lastTreeHeight, Block.LEAVES.id);
        boolean noHardBlocks = !world.hasHardBlocks(x - 1, y - 1, 3, 1);
        boolean trunkFree = world.onlyEmptyBlocks(x, y - height, 1, height);
        boolean crownFree = world.onlyEmptyBlocks(x - 3, y - height - 3, 7, height - 1);
        if (hasLiquids || hasLeaves || !noHardBlocks || !trunkFree || !crownFree) {
            return false;
        }
        generator.removeBlocks(x - 1, y - 1, 3, 1);
        world.setBlock(x, y - height - 3, Block.LEAVES);
        generator.fillRegion_Block(x - 1, y - height - 2, 3, 1, Block.LEAVES);
        generator.fillRegion_Block(x - 2, y - height - 1, 5, 1, Block.LEAVES);
        generator.fillRegion_Block(x - 1, y - height, 3, 1, Block.LEAVES);
        world.setBlock(x - 1, y - 1, Block.TREE, 1);
        world.setBlock(x + 1, y - 1, Block.TREE, 2);
        generator.setWallIfEmpty(x - 1, y, Wall.DIRT);
        generator.setWallIfEmpty(x, y, Wall.DIRT);
        generator.setWallIfEmpty(x + 1, y, Wall.DIRT);
        generator.setBlockIfEmpty(x - 1, y, Block.DIRT);
        generator.setBlockIfEmpty(x, y, Block.DIRT);
        generator.setBlockIfEmpty(x + 1, y, Block.DIRT);
        int lastSide = 0;
        for (int row = y - 1; row >= y - height; row--) {
            world.setBlock(x, row, Block.TREE, 8);
            if (row < y - 3 && row > y - height + 2 && Random.probability() < 0.7) {
                int side;
                if (lastSide == 0) {
                    side = Random.nextInt(0, 1) == 0 ? -1 : 1;
                } else {
                    side = lastSide == 1 ? -1 : 1;
                }
                if (side == 1) {
                    if (world.tiles[x + 2 + (row + 1) * world.tilesX].getBlockId() == Block.TREE.id) {
                        continue;
                    }
                    generator.fillRegion_Block(x + 2, row - 1, 2, 3, Block.LEAVES);
                    generator.fillRegion_Block(x + 1, row, 2, 1, Block.TREE, 36);
                } else {
                    if (world.tiles[x - 2 + (row + 1) * world.tilesX].getBlockId() == Block.TREE.id) {
                        continue;
                    }
                    generator.fillRegion_Block(x - 3, row - 1, 2, 3, Block.LEAVES);
                    generator.fillRegion_Block(x - 2, row, 2, 1, Block.TREE, 20);
                }
                lastSide = side;
            }
        }
        return true;
    }

    public boolean tryAddMediumTree(int x, int y) {
        int height = Random.nextInt(11, 14);
        lastTreeX = x - 4;
        lastTreeY = y - height - 4;
        lastTreeWidth = 9;
        lastTreeHeight = height + 4;
        boolean hasLiquids = world.hasLiquids(x - 1, y - 1, 3, 1);
        boolean hasLeaves = world.hasBlocks(lastTreeX - 1, lastTreeY, 1, lastTreeHeight, Block.LEAVES.id);
        boolean noHardBlocks = !world.hasHardBlocks(x - 1, y - 1, 3, 1);
        boolean trunkFree = world.onlyEmptyBlocks(x, y - height, 1, height);
        boolean crownFree = world.onlyEmptyBlocks(x - 4, y - height - 4, 9, height - 2);
        if (hasLiquids || hasLeaves || !noHardBlocks || !trunkFree || !crownFree) {
            return false;
        }
        generator.removeBlocks(x - 1, y - 1, 3, 1);
        world.setBlock(x, y - height - 4, Block.LEAVES);
        generator.fillRegion_Block(x - 1, y - height - 3, 3, 1, Block.LEAVES);
        generator.fillRegion_Block(x - 2, y - height - 2, 5, 1, Block.LEAVES);
        generator.fillRegion_Block(x - 3, y - height - 1, 7, 1, Block.LEAVES);
        generator.fillRegion_Block(x - 2, y - height, 5, 1, Block.LEAVES);
        generator.fillRegion_Block(x - 1, y - height + 1, 3, 1, Block.LEAVES);
        world.setBlock(x - 1, y - 1, Block.TREE, 1);
        world.setBlock(x + 1, y - 1, Block.TREE, 2);
        generator.setWallIfEmpty(x - 1, y, Wall.DIRT);
        generator.setWallIfEmpty(x, y, Wall.DIRT);
        generator.setWallIfEmpty(x + 1, y, Wall.DIRT);
        generator.setBlockIfEmpty(x - 1, y, Block.DIRT);
        generator.setBlockIfEmpty(x, y, Block.DIRT);
        generator.setBlockIfEmpty(x + 1, y, Block.DIRT);
        int lastSide = 0;
        for (int row = y - 1; row >= y - height; row--) {
            world.setBlock(x, row, Block.TREE, 24);
            if (row < y - 5 && row > y - height + 3 && Random.probability() < 0.7) {
                int side;
                if (lastSide == 0) {
                    side = Random.nextInt(0, 1) == 0 ? -1 : 1;
                } else {
                    side = lastSide == 1 ? -1 : 1;
                }
                if (side == 1) {
                    if (world.tiles[x + 3 + (row + 1) * world.tilesX].getBlockId() == Block.TREE.id) {
                        continue;
                    }
                    generator.fillRegion_Block(x + 2, row - 2, 3, 4, Block.LEAVES);
                    generator.fillRegion_Block(x + 1, row, 3, 1, Block.TREE, 36);
                    world.setBlock(x + 3, row - 1, Block.TREE, 4);
                } else {
                    if (world.tiles[x - 3 + (row + 1) * world.tilesX].getBlockId() == Block.TREE.id) {
                        continue;
                    }
                    generator.fillRegion_Block(x - 4, row - 2, 3, 4, Block.LEAVES);
                    generator.fillRegion_Block(x - 3, row, 3, 1, Block.TREE, 20);
                    world.setBlock(x - 3, row - 1, Block.TREE, 4);
                }
                lastSide = side;
            }
        }
        return true;
    }

    public boolean tryAddBigTree(int x, int y) {
        int height = Random.nextInt(15, 19);
        lastTreeX = x - 5;
        lastTreeY = y - height - 5;
        lastTreeWidth = 12;
        lastTreeHeight = height + 5;
        boolean hasLiquids = world.hasLiquids(x - 1, y - 1, 4, 1);
        boolean hasLeaves = world.hasBlocks(lastTreeX - 1, lastTreeY, 1, lastTreeHeight, Block.LEAVES.id);
        boolean noHardBlocks = !world.hasHardBlocks(x - 1, y - 1, 4, 1);
        boolean trunkFree = world.onlyEmptyBlocks(x, y - height, 2, height);
        boolean crownFree = world.onlyEmptyBlocks(x - 5, y - height - 5, 12, height - 1);
        if (hasLiquids || hasLeaves || !noHardBlocks || !trunkFree || !crownFree) {
            return false;
        }
        generator.removeBlocks(x - 1, y - 1, 4, 1);
        generator.fillRegion_Block(x, y - height - 5, 2, 1, Block.LEAVES);
        generator.fillRegion_Block(x - 1, y - height - 4, 4, 1, Block.LEAVES);
        generator.fillRegion_Block(x - 2, y - height - 3, 6, 1, Block.LEAVES);
        generator.fillRegion_Block(x - 3, y - height - 2, 8, 1, Block.LEAVES);
        generator.fillRegion_Block(x - 4, y - height - 1, 10, 1, Block.LEAVES);
        generator.fillRegion_Block(x - 3, y - height, 8, 1, Block.LEAVES);
        generator.fillRegion_Block(x - 2, y - height + 1, 6, 1, Block.LEAVES);
        generator.fillRegion_Block(x - 1, y - height + 2, 4, 1, Block.LEAVES);
        world.setBlock(x - 1, y - 1, Block.TREE, 1);
        world.setBlock(x + 2, y - 1, Block.TREE, 2);
        generator.setWallIfEmpty(x - 1, y, Wall.DIRT);
        generator.setWallIfEmpty(x, y, Wall.DIRT);
        generator.setWallIfEmpty(x + 1, y, Wall.DIRT);
        generator.setWallIfEmpty(x + 2, y, Wall.DIRT);
        generator.setBlockIfEmpty(x - 1, y, Block.DIRT);
        generator.setBlockIfEmpty(x, y, Block.DIRT);
        generator.setBlockIfEmpty(x + 1, y, Block.DIRT);
        generator.setBlockIfEmpty(x + 2, y, Block.DIRT);
        int lastSide = 0;
        for (int row = y - 1; row >= y - height; row--) {
            world.setBlock(x, row, Block.TREE, 40);
            world.setBlock(x + 1, row, Block.TREE, 44);
            if (row < y - 7 && row > y - height + 3 && Random.probability() < 0.7) {
                int side;
                if (lastSide == 0) {
                    side = Random.nextInt(0, 1) == 0 ? -1 : 1;
                } else {
                    side = lastSide == 1 ? -1 : 1;
                }
                if (side == 1) {
                    if (world.tiles[x + 5 + (row + 1) * world.tilesX].getBlockId() == Block.TREE.id) {
                        continue;
                    }
                    generator.fillRegion_Block(x + 3, row - 2, 4, 4, Block.LEAVES);
                    generator.fillRegion_Block(x + 2, row, 4, 1, Block.TREE, 36);
                    world.setBlock(x + 5, row - 1, Block.TREE, 4);
                    world.tiles[x + 3 + (row - 2) * world.tilesX].setBlockId(0);
                } else {
                    if (world.tiles[x - 4 + (row + 1) * world.tilesX].getBlockId() == Block.TREE.id) {
                        continue;
                    }
                    generator.fillRegion_Block(x - 5, row - 2, 4, 4, Block.LEAVES);
                    generator.fillRegion_Block(x - 4, row, 4, 1, Block.TREE, 20);
                    world.setBlock(x - 4, row - 1, Block.TREE, 4);
                    world.tiles[x - 2 + (row - 2) * world.tilesX].setBlockId(0);
                }
                lastSide = side;
            }
        }
        return true;
    }
}
