package com.orion;

/**
 * Port of orion.worlds.generators.earth.CavesGenerator: the underground tunnel network.
 * Perlin noise carves caves through stone/dirt/grass, floods deep tunnels with water
 * (y 150..370) and magma (y 410..490), adds stalactites, water pockets and cave flora.
 */
public final class CavesGenerator extends Generator {
    public CavesGenerator(World world) {
        super(world);
    }

    @Override
    public void generate() {
        double[] noise = PerlinNoise.getNoise(world.tilesX, world.tilesY, 4, 7, 1, 25);
        cutThroughCaves(noise);
        for (int x = 0; x < world.tilesX; x += 4) {
            int y = Random.nextInt(150, 170);
            while (y < world.tilesY) {
                normalizeLiquid(x, y);
                y += 6;
            }
        }
        for (int x = 0; x < world.tilesX; x += 2) {
            int y = 80;
            while (y < world.tilesY) {
                if (y <= 370 || y >= 400) {
                    addPuddles(x, y);
                }
                y += 2;
            }
        }
        addFlora(noise);
    }

    private void cutThroughCaves(double[] noise) {
        for (int x = 0; x < world.tilesX; x++) {
            for (int y = 0; y < world.tilesY; y++) {
                int index = x + y * world.tilesX;
                double value = noise[index];
                Tile tile = world.tiles[index];
                int blockId = tile.getBlockId();
                if (blockId != Block.STONE.id && blockId != Block.DIRT.id && blockId != Block.GRASS.id) {
                    continue;
                }
                if (value > 0.48 && value < 0.5 && y > 40 && y <= 60) {
                    if (tile.getLiquidId() == 0) {
                        if (blockId == Block.GRASS.id) {
                            tile.setBlockId(0);
                            tile.setBlockData(0);
                        } else {
                            tile.setBlockId(0);
                        }
                    }
                }
                if (value > 0.47 && value < 0.51 && y > 60 && y <= 80) {
                    tile.setBlockId(0);
                }
                if (value > 0.46 && value < 0.57 && y > 80) {
                    tile.setBlockId(0);
                    if (Random.probability() < 0.2 && canPlaceStalactite(x, y - 1)) {
                        placeStalactite(x, y - 1);
                    }
                }
                if (value > 0.7 && value < 1) {
                    if (y >= 140 && y < 150) {
                        tile.setBlockId(0);
                        if (Random.probability() < 0.3 && canPlaceStalactite(x, y - 1)
                            && !world.hasLiquids(x, y - 1, 1, 3)) {
                            placeStalactite(x, y - 1);
                        }
                    } else if (y >= 150 && y <= 370) {
                        tile.setBlockId(0);
                        world.setLiquid(x, y, Liquids.WATER_ID);
                    }
                }
                if (y >= 400 && y < 490) {
                    if (value > 0 && value < 0.35 || value > 0.7 && value < 0.8) {
                        tile.setBlockId(0);
                        if (y >= 400 && y < 410) {
                            if (Random.probability() < 0.3 && canPlaceStalactite(x, y - 1)
                                && !world.hasLiquids(x, y - 1, 1, 3)) {
                                placeStalactite(x, y - 1);
                            }
                        } else if (y >= 410) {
                            tile.setBlockId(0);
                            world.setLiquid(x, y, Liquids.MAGMA_ID);
                        }
                    }
                }
            }
        }
    }

    private boolean canPlaceStalactite(int x, int y) {
        if (x < 0 || x >= world.tilesX || y <= 0 || y + 1 >= world.tilesY) {
            return false;
        }
        Tile above = world.tiles[x + (y - 1) * world.tilesX];
        if (above.getBlockId() == 0) {
            return false;
        }
        Block aboveBlock = Block.BLOCKS[above.getBlockId()];
        if (aboveBlock == null || !aboveBlock.hard) {
            return false;
        }
        if (world.tiles[x + y * world.tilesX].getBlockId() != 0) {
            return false;
        }
        return world.tiles[x + (y + 1) * world.tilesX].getBlockId() == 0;
    }

    /** Port of StalactiteItem.setItem: two cells, shape in bits 6..7, lower cell flagged in bit 0. */
    private void placeStalactite(int x, int y) {
        int shape = Random.nextInt(0, 3);
        world.setBlock(x, y, Block.STALACTITE, shape << 6);
        world.setBlock(x, y + 1, Block.STALACTITE, (shape << 6) | 1);
    }

    private void normalizeLiquid(int x, int y) {
        Tile tile = world.tiles[x + y * world.tilesX];
        if (tile.getLiquidId() == 0) {
            return;
        }
        int leftEdge = -1;
        int rightEdge = -1;
        int cx = x;
        while (cx >= 0) {
            Tile column = world.tiles[cx + y * world.tilesX];
            if (column.getBlockId() == Block.STONE.id) {
                leftEdge = cx + 1;
                break;
            }
            if (column.getLiquidId() == 0) {
                return;
            }
            int up = y - 1;
            int steps = 0;
            boolean solidWall = false;
            while (steps < 12) {
                Tile above = world.tiles[cx + up * world.tilesX];
                if (above.getBlockId() != Block.STONE.id) {
                    if (above.getLiquidId() == 0) {
                        return;
                    }
                    up--;
                    steps++;
                    continue;
                }
                solidWall = true;
                break;
            }
            if (!solidWall) {
                return;
            }
            cx--;
        }
        int cx2 = x + 1;
        while (cx2 < world.tilesX) {
            Tile column = world.tiles[cx2 + y * world.tilesX];
            if (column.getBlockId() == Block.STONE.id) {
                rightEdge = cx2 - 1;
                break;
            }
            if (column.getLiquidId() == 0) {
                return;
            }
            int up = y - 1;
            int steps = 0;
            boolean solidWall = false;
            while (steps < 12) {
                Tile above = world.tiles[cx2 + up * world.tilesX];
                if (above.getBlockId() != Block.STONE.id) {
                    if (above.getLiquidId() == 0) {
                        return;
                    }
                    up--;
                    steps++;
                    continue;
                }
                solidWall = true;
                break;
            }
            if (!solidWall) {
                return;
            }
            cx2++;
        }
        if (leftEdge < 0 || rightEdge < 0) {
            return;
        }
        int row = y - 1;
        while (true) {
            Tile above = world.tiles[leftEdge + row * world.tilesX];
            if (above.getLiquidId() == 0) {
                break;
            }
            Tile outside = world.tiles[leftEdge - 1 + row * world.tilesX];
            if (outside.getLiquidId() != 0) {
                return;
            }
            row--;
        }
        row = y - 1;
        while (true) {
            Tile above = world.tiles[rightEdge + row * world.tilesX];
            if (above.getLiquidId() == 0) {
                break;
            }
            Tile outside = world.tiles[rightEdge + 1 + row * world.tilesX];
            if (outside.getLiquidId() != 0) {
                return;
            }
            row--;
        }
        for (int col = leftEdge; col <= rightEdge; col++) {
            int r = y;
            while (true) {
                Tile cell = world.tiles[col + r * world.tilesX];
                if (cell.getLiquidId() == 0) {
                    break;
                }
                if (cell.getBlockId() != 0) {
                    generator.removeBlock(col, r);
                }
                cell.setLiquidId(0);
                cell.setLiquidState(0);
                cell.setLiquidTimeCounter(0);
                r--;
            }
            if (Random.probability() < 0.3 && canPlaceStalactite(col, r + 1)
                && !world.hasLiquids(col, r + 1, 1, 3)) {
                placeStalactite(col, r + 1);
            }
        }
        int bottomLimit = world.tilesY - 10;
        for (int col = 0; col < world.tilesX; col++) {
            for (int r = 80; r < bottomLimit; r++) {
                Tile cell = world.tiles[col + r * world.tilesX];
                if (cell.getLiquidId() == 0) {
                    continue;
                }
                if (col - 1 >= 0) {
                    Tile left = world.tiles[col - 1 + r * world.tilesX];
                    if (left.getLiquidId() == 0 && left.getBlockId() != Block.STONE.id) {
                        cell.setLiquidId(0);
                        cell.setLiquidState(0);
                        cell.setLiquidTimeCounter(0);
                        continue;
                    }
                }
                if (col + 1 < world.tilesX) {
                    Tile right = world.tiles[col + 1 + r * world.tilesX];
                    if (right.getLiquidId() == 0 && right.getBlockId() != Block.STONE.id) {
                        cell.setLiquidId(0);
                        cell.setLiquidState(0);
                        cell.setLiquidTimeCounter(0);
                        continue;
                    }
                }
                Tile below = world.tiles[col + (r + 1) * world.tilesX];
                if (below.getLiquidId() == 0 && below.getBlockId() != Block.STONE.id) {
                    cell.setLiquidId(0);
                    cell.setLiquidState(0);
                    cell.setLiquidTimeCounter(0);
                }
            }
        }
    }

    private void addPuddles(int x, int y) {
        if (world.hasHardBlock(x, y)) {
            return;
        }
        int bottomLimit = world.tilesY - 4;
        int r = y + 1;
        while (r < bottomLimit) {
            Tile cell = world.tiles[x + r * world.tilesX];
            if (cell.getBlockId() == Block.STONE.id) {
                y = r - 1;
                break;
            }
            r++;
        }
        if (y > 370 && y < 400) {
            return;
        }
        if (world.hasLiquid(x, y) || !world.hasBlock(x - 1, y, Block.STONE)
            || !world.hasEmptyBlock(x + 1, y)) {
            return;
        }
        int rightStone = -1;
        int cx = x + 1;
        int counter = 0;
        while (cx < world.tilesX) {
            if (counter == 10) {
                return;
            }
            Tile cell = world.tiles[cx + y * world.tilesX];
            if (cell.getLiquidId() != 0) {
                return;
            }
            if (cell.getBlockId() == Block.STONE.id) {
                rightStone = cx;
                break;
            }
            int ry = y + 1;
            int steps = 0;
            while (ry < bottomLimit) {
                if (steps == 2) {
                    return;
                }
                Tile below = world.tiles[cx + ry * world.tilesX];
                if (below.getLiquidId() != 0) {
                    return;
                }
                if (below.getBlockId() == Block.STONE.id) {
                    break;
                }
                ry++;
                steps++;
            }
            cx++;
            counter++;
        }
        if (rightStone == -1) {
            return;
        }
        int ry = y + 1;
        while (ry < bottomLimit) {
            Tile cell = world.tiles[x + ry * world.tilesX];
            if (cell.getBlockId() == Block.STONE.id) {
                break;
            }
            if (world.tiles[x - 1 + ry * world.tilesX].getBlockId() != Block.STONE.id) {
                return;
            }
            ry++;
        }
        ry = y + 1;
        while (ry < bottomLimit) {
            Tile cell = world.tiles[rightStone - 1 + ry * world.tilesX];
            if (cell.getBlockId() == Block.STONE.id) {
                break;
            }
            if (world.tiles[rightStone + ry * world.tilesX].getBlockId() != Block.STONE.id) {
                return;
            }
            ry++;
        }
        for (int col = x; col < rightStone; col++) {
            int r2 = y;
            while (r2 < bottomLimit) {
                Tile cell = world.tiles[col + r2 * world.tilesX];
                if (cell.getBlockId() == Block.STONE.id) {
                    break;
                }
                if (cell.getBlockId() != 0) {
                    generator.removeBlock(col, r2);
                }
                int liquidId = 0;
                if (r2 >= 400) {
                    liquidId = Liquids.MAGMA_ID;
                } else if (r2 <= 370) {
                    liquidId = Liquids.WATER_ID;
                }
                world.setLiquid(col, r2, liquidId);
                r2++;
            }
        }
    }

    private void addFlora(double[] noise) {
        for (int x = 0; x < world.tilesX; x++) {
            for (int y = 80; y < world.tilesY - 10; y++) {
                int index = x + y * world.tilesX;
                double value = noise[index];
                Tile tile = world.tiles[index];
                if (tile.getBlockId() != 0) {
                    continue;
                }
                if (y >= 140 && y < 370 && value > 0.7 && value < 1) {
                    if (tile.getLiquidId() != 0 && Random.probability() < 0.1) {
                        if (!hasCoralInRegion(x - 5, y - 5, 11, 11)) {
                            world.setBlock(x, y, Random.bool() ? Block.BLUE_CORAL : Block.GREEN_CORAL);
                        }
                    }
                } else if (!(y >= 400 && y < 490 && (value > 0 && value < 0.35 || value > 0.7 && value < 0.8))) {
                    if (tile.getLiquidId() != 0) {
                        continue;
                    }
                    Tile above = world.tiles[x + (y - 1) * world.tilesX];
                    Tile below = world.tiles[x + (y + 1) * world.tilesX];
                    if (y >= 400) {
                        if (Random.probability() < 0.1 && !world.hasBlocks(x - 3, y - 3, 7, 7, Block.FIREFLOWER.id)) {
                            if (below.getBlockId() == Block.STONE.id) {
                                world.setBlock(x, y, Block.FIREFLOWER);
                                continue;
                            }
                        }
                        if (Random.probability() < 0.07) {
                            if (above.getBlockId() == Block.STONE.id || below.getBlockId() == Block.STONE.id) {
                                world.setBlock(x, y, Block.SLUG_EGGS);
                                continue;
                            }
                        }
                    } else if (y <= 380 && Random.probability() < 0.008
                        && !world.hasBlocks(x - 4, y - 4, 9, 9, Block.PERESVET.id)) {
                        if (tile.getWallId() != 0) {
                            world.setBlock(x, y, Block.PERESVET);
                        }
                    } else if (below.getBlockId() == Block.STONE.id) {
                        if (y < 180 && Random.probability() < 0.07) {
                            world.setBlock(x, y, Block.RED_MUSHROOM);
                        } else if (y >= 180 && y <= 380 && Random.probability() < 0.07) {
                            world.setBlock(x, y, Block.WITCHES_MUSHROOM);
                        }
                    }
                }
            }
        }
    }

    private boolean hasCoralInRegion(int x, int y, int w, int h) {
        int x0 = Math.max(0, x);
        int y0 = Math.max(0, y);
        int x1 = Math.min(world.tilesX, x + w);
        int y1 = Math.min(world.tilesY, y + h);
        for (int i = x0; i < x1; i++) {
            for (int j = y0; j < y1; j++) {
                int id = world.tiles[i + j * world.tilesX].getBlockId();
                if (id == Block.BLUE_CORAL.id || id == Block.GREEN_CORAL.id) {
                    return true;
                }
            }
        }
        return false;
    }
}
