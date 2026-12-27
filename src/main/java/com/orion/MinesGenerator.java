package com.orion;

/**
 * Port of orion.worlds.generators.earth.MinesGenerator: abandoned mines with plank walls,
 * wooden floors, brick passage pieces, torches, web, skulls and occasional chests.
 * Generated after GrassGenerator and before SandsAndClaysGenerator/OresGenerator,
 * like the original EarthWorldGenerator order.
 */
public final class MinesGenerator extends Generator {
    public MinesGenerator(World world) {
        super(world);
    }

    @Override
    public void generate() {
        int x;
        int y;
        do {
            x = Random.nextInt(20, world.tilesX - 20);
            y = Random.nextInt(80, 450);
        } while (!addMine(x, y));
    }

    private boolean addMine(int startX, int startY) {
        int pointCount = Random.nextInt(3, 6);
        int direction = Random.bool() ? -1 : 1;
        int[] points = new int[pointCount * 2];
        points[0] = startX;
        points[1] = startY;
        int index = 2;
        while (index < points.length) {
            int x = Random.nextInt(10, 20) * direction;
            int y = Random.nextInt(-10, 10);
            x += points[index - 2];
            y += points[index - 1];
            // The original writes into a zero-initialised vector slot with +=, so the new point is the step.
            points[index] = x;
            points[index + 1] = y;
            if (x < 0 || x >= world.tilesX || y < 0 || y <= 70) {
                return false;
            }
            index += 2;
        }
        int minX = Integer.MAX_VALUE;
        int maxX = 0;
        int minY = Integer.MAX_VALUE;
        int maxY = 0;
        for (int i = 0; i < points.length; i += 2) {
            int px = points[i];
            int py = points[i + 1];
            if (px < minX) {
                minX = px;
            }
            if (px > maxX) {
                maxX = px;
            }
            if (py < minY) {
                minY = py;
            }
            if (py > maxY) {
                maxY = py;
            }
        }
        minY -= 5;
        maxY += 5;
        if (!world.onlyBlocks(minX, minY, maxX - minX, maxY - minY, Block.STONE.id)) {
            return false;
        }
        int mobRoom = Random.nextInt(1, pointCount - 1);
        index = 2;
        while (index < points.length) {
            int x1 = points[index - 2];
            int y1 = points[index - 1];
            int x2 = points[index];
            int y2 = points[index + 1];
            addPartMine(x1, y1, x2, y2, index * 0.5 == mobRoom);
            if (index == 2) {
                world.setBlock(x1, y1 + 4, Block.WOOD);
                generator.fillRegion_Block(x1, y1 - 4, 1, 5, Block.WOOD, 0);
                addPassage(x1, y1 + 1, -direction);
                if (Random.probability() < 0.3) {
                    world.setBlock(x1 + direction, y1, Block.SMALL_TORCH);
                    if (direction == 1) {
                        setTorchInLeft(x1 + direction, y1);
                    } else {
                        setTorchInRight(x1 + direction, y1);
                    }
                }
            }
            if (index == points.length - 2) {
                world.setBlock(x2, y2 + 4, Block.WOOD);
                generator.fillRegion_Block(x2, y2 - 4, 1, 5, Block.WOOD, 0);
                addPassage(x2, y2 + 1, direction);
                if (Random.probability() < 0.3) {
                    world.setBlock(x2 - direction, y2, Block.SMALL_TORCH);
                    if (direction == 1) {
                        setTorchInRight(x2 - direction, y2);
                    } else {
                        setTorchInLeft(x2 - direction, y2);
                    }
                }
            }
            index += 2;
        }
        return true;
    }

    private void addPartMine(int x1, int y1, int x2, int y2, boolean uniqueRoom) {
        double fromX = x1 * 32 + 32 * 0.5;
        double fromY = y1 * 32 + 32 * 0.5;
        double toX = x2 * 32 + 32 * 0.5;
        double toY = y2 * 32 + 32 * 0.5;
        int prevTileX = -1;
        int prevTileY = -1;
        double pointX = fromX;
        double pointY = fromY;
        double length = Math.sqrt((toX - fromX) * (toX - fromX) + (toY - fromY) * (toY - fromY));
        double stepX = (toX - fromX) / length;
        double stepY = (toY - fromY) / length;
        int mobTileX = 0;
        if (uniqueRoom) {
            if (x1 - x2 < 0) {
                mobTileX = Random.nextInt(x1 + 2, x2 - 2);
            } else {
                mobTileX = Random.nextInt(x2 + 2, x1 - 2);
            }
        }
        while (true) {
            pointX += stepX;
            pointY += stepY;
            if (fromX < toX && pointX > toX || fromX > toX && pointX < toX) {
                break;
            }
            if (fromY < toY && pointY > toY || fromY > toY && pointY < toY) {
                return;
            }
            int tileX = (int) (pointX / 32);
            int tileY = (int) (pointY / 32);
            if (!(tileX == prevTileX && tileY == prevTileY)) {
                if (Random.probability() < 0.9) {
                    Tile tile = world.tiles[tileX + (tileY - 4) * world.tilesX];
                    if (tile.getBlockId() != Block.CHEST.id) {
                        removeBlock(tileX, tileY - 4);
                        world.setBlock(tileX, tileY - 4, Block.WOOD);
                    }
                }
                boolean floor = false;
                if (uniqueRoom && tileX == mobTileX || Random.probability() < 0.9) {
                    Tile tile = world.tiles[tileX + (tileY + 4) * world.tilesX];
                    if (tile.getBlockId() != Block.CHEST.id) {
                        floor = true;
                        removeBlock(tileX, tileY + 4);
                        world.setBlock(tileX, tileY + 4, Block.WOOD);
                    }
                }
                for (int y = tileY - 3; y < tileY + 4; y++) {
                    Tile tile = world.tiles[tileX + y * world.tilesX];
                    int blockId = tile.getBlockId();
                    if (blockId != Block.WOOD.id && blockId != Block.CHEST.id && blockId != Block.BIG_WEB.id) {
                        removeBlock(tileX, y);
                    }
                    world.removeLiquid(tileX, y);
                    if (Random.probability() < 0.94) {
                        world.setWall(tileX, y, Wall.PLANKED);
                    }
                    if (blockId == 0 && Random.probability() < 0.05) {
                        world.setBlock(tileX, y, Block.WEB);
                    }
                }
                if (Random.probability() < 0.05 && world.hasHardBlock(tileX, tileY + 4)
                    && world.hasEmptyBlock(tileX, tileY + 3)) {
                    world.setBlock(tileX, tileY + 3, Block.SKULLS);
                }
                if (uniqueRoom && tileX == mobTileX) {
                    uniqueRoom = false;
                    // world.addMultipleUniqueMobSpawn(tileX, tileY, 6): the port has no mobs.
                }
                if (Random.probability() < 0.04 && floor && tileX != x1 && tileX != x2
                    && tileX != x1 - 1 && tileX != x1 + 1 && tileX != x2 - 1 && tileX != x2 + 1) {
                    int floorX;
                    int chestX;
                    if (fromX < toX) {
                        floorX = tileX - 1;
                        chestX = tileX - 1;
                    } else {
                        floorX = tileX + 1;
                        chestX = tileX;
                    }
                    Tile chestSpace = world.tiles[chestX + (tileY + 3) * world.tilesX];
                    Tile otherSpace = world.tiles[floorX + (tileY + 3) * world.tilesX];
                    if (chestSpace.getBlockId() == 0 && otherSpace.getBlockId() == 0) {
                        Tile support = world.tiles[floorX + (tileY + 4) * world.tilesX];
                        if (support.getBlockId() == Block.WOOD.id) {
                            addChest(chestX, tileY + 3);
                        }
                    }
                }
                prevTileX = tileX;
                prevTileY = tileY;
            }
        }
    }

    private void addPassage(int x, int y, int direction) {
        boolean foundEmpty = false;
        int length = Random.nextInt(2, 5);
        generator.fillRegion_Items(x, y, 1, 3,
            new Block[] {Block.MOSS_STONE_BRICK, Block.STONE_BRICK}, new double[] {0.6, 1});
        for (int step = 0; step < length; step++) {
            for (int row = 0; row < 3; row++) {
                int px = x + (step + 1) * direction;
                int py = y + row;
                Tile tile = world.tiles[px + py * world.tilesX];
                if (tile.getBlockId() == 0) {
                    foundEmpty = true;
                } else if (Random.probability() < 0.4) {
                    removeBlock(px, py);
                    if (Random.probability() < 0.4) {
                        world.setBlock(px, py, Block.WEB);
                    }
                } else if (Random.probability() < 0.7) {
                    world.setBlock(px, py, Block.MOSS_STONE_BRICK);
                } else {
                    world.setBlock(px, py, Block.STONE_BRICK);
                }
            }
            if (foundEmpty) {
                break;
            }
        }
        if (foundEmpty) {
            return;
        }
        for (int step = 0; step < 2; step++) {
            for (int row = 0; row < 3; row++) {
                int px = x + (step + 1 + length) * direction;
                int py = y + row;
                Tile tile = world.tiles[px + py * world.tilesX];
                if (tile.getBlockId() == Block.STONE.id) {
                    if (Random.probability() >= 0.6) {
                        removeBlock(px, py);
                        if (Random.probability() < 0.7) {
                            world.setBlock(px, py, Block.MOSS_STONE_BRICK);
                        } else {
                            world.setBlock(px, py, Block.STONE_BRICK);
                        }
                    }
                }
            }
        }
    }

    private void addChest(int x, int y) {
        // Original: Item.CHEST.setItem + EarthWorldGenerator.chestFill.addChest; the port has no
        // tile entities or chest loot, so only the chest block is placed.
        world.setBlock(x, y, Block.CHEST, 0);
        if (x + 1 < world.tilesX) {
            world.setBlock(x + 1, y, Block.CHEST, 1);
        }
    }

    private void removeBlock(int x, int y) {
        int blockId = world.tiles[x + y * world.tilesX].getBlockId();
        if (blockId != 0) {
            world.removeBlock(x, y, Block.BLOCKS[blockId]);
        }
    }

    private void setTorchInLeft(int x, int y) {
        setTorchOrientation(x, y, 2);
    }

    private void setTorchInRight(int x, int y) {
        setTorchOrientation(x, y, 3);
    }

    /** Port of TorchItem.setTorchInLeft / setTorchInRight: lower two block data bits hold the side. */
    private void setTorchOrientation(int x, int y, int orientation) {
        Tile tile = world.tiles[x + y * world.tilesX];
        tile.setBlockData((tile.getBlockData() & 252) | orientation);
    }
}
