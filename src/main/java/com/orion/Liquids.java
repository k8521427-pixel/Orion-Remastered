package com.orion;

/** Port of orion.worlds.Liquids: water and magma spreading with liquidState 0..8. */
public final class Liquids {
    public static final int WATER_ID = 1;
    public static final int MAGMA_ID = 2;
    public static final int BEGIN_STATE = 6;
    public static final int SOURCE_STATE = 7;
    public static final int FALLING_STATE = 8;
    public static final int WATER_SPEED = 1;
    public static final int MAGMA_SPEED = 4;

    private final World world;
    public int prevLiquidState = -1;

    public Liquids(World world) {
        this.world = world;
    }

    public boolean canPlace(int x, int y) {
        Tile tile = world.tiles[x + y * world.tilesX];
        if (tile.getLiquidId() != 0) {
            return false;
        }
        if (tile.getBlockId() != 0) {
            Block block = Block.BLOCKS[tile.getBlockId()];
            if (block != null && block.hard) {
                return false;
            }
        }
        if (tile.getWallId() != 0) {
            return true;
        }
        if (x - 1 >= 0 && world.hasWallOrHardBlock(x - 1, y)) {
            return true;
        }
        if (x + 1 < world.tilesX && world.hasWallOrHardBlock(x + 1, y)) {
            return true;
        }
        if (y - 1 >= 0 && world.hasWallOrHardBlock(x, y - 1)) {
            return true;
        }
        return y + 1 < world.tilesY && world.hasWallOrHardBlock(x, y + 1);
    }

    /** Port of Liquids.getTexture(x, y, tile, false): frame drawn on top of the world. */
    public AtlasRegistry.Region getTexture(AtlasRegistry atlas, int x, int y, Tile tile) {
        String prefix = tile.getLiquidId() == MAGMA_ID ? "tiles/magma_" : "tiles/water_";
        int index;
        if (tile.getLiquidState() == SOURCE_STATE) {
            boolean liquidAbove = y - 1 >= 0 && world.tiles[x + (y - 1) * world.tilesX].getLiquidId() != 0;
            index = liquidAbove ? 8 : 7;
        } else {
            index = tile.getLiquidState();
        }
        return atlas.get(prefix + index);
    }

    public void updateLiquid(int x, int y, Tile tile) {
        if (tile.getLiquidId() == WATER_ID) {
            tile.setLiquidTimeCounter(1);
        } else if (tile.getLiquidId() == MAGMA_ID) {
            tile.setLiquidTimeCounter(4);
        }
        if (tile.getLiquidState() != SOURCE_STATE) {
            checkSource(x, y, tile);
        }
        if (tile.getLiquidId() == 0) {
            prevLiquidState = -1;
            return;
        }
        prevLiquidState = tile.getLiquidState();
        if (y + 1 < world.tilesY) {
            Tile below = world.tiles[x + (y + 1) * world.tilesX];
            if (below.getLiquidId() != 0) {
                if (below.getLiquidId() != tile.getLiquidId()) {
                    liquidCollide(x, y + 1);
                } else if (below.getLiquidState() < SOURCE_STATE) {
                    below.setLiquidState(FALLING_STATE);
                }
                if (below.getLiquidState() != SOURCE_STATE) {
                    return;
                }
            } else if (!hasLiquidOrSolidBlock(below)) {
                below.setLiquidId(tile.getLiquidId());
                below.setLiquidState(FALLING_STATE);
                if (below.getLiquidId() == WATER_ID) {
                    below.setLiquidTimeCounter(0);
                } else if (below.getLiquidId() == MAGMA_ID) {
                    below.setLiquidTimeCounter(3);
                }
                if (below.getBlockId() != 0) {
                    world.removeBlockIfUnstable(x, y + 1);
                }
                return;
            }
        }
        if (tile.getLiquidState() > 0) {
            if (x + 1 < world.tilesX) {
                checkSideLiquid(tile, x + 1, y, 1);
            }
            if (x - 1 > 0) {
                checkSideLiquid(tile, x - 1, y, 0);
            }
        }
    }

    public void updateLiquidRecursive(int x, int y, Tile tile) {
        if (tile.getLiquidState() != SOURCE_STATE) {
            checkSourceSpecial(x, y, tile);
        }
        if (tile.getLiquidId() == 0) {
            return;
        }
        if (y + 1 < world.tilesY) {
            Tile below = world.tiles[x + (y + 1) * world.tilesX];
            if (below.getLiquidId() != 0) {
                if (below.getLiquidId() != tile.getLiquidId()) {
                    liquidCollide(x, y + 1);
                } else if (below.getLiquidState() < SOURCE_STATE) {
                    below.setLiquidState(FALLING_STATE);
                    updateLiquidRecursive(x, y + 1, below);
                }
                if (below.getLiquidState() != SOURCE_STATE) {
                    return;
                }
            } else if (!hasLiquidOrSolidBlock(below)) {
                below.setLiquidId(tile.getLiquidId());
                below.setLiquidState(FALLING_STATE);
                if (below.getLiquidId() == WATER_ID) {
                    below.setLiquidTimeCounter(0);
                } else if (below.getLiquidId() == MAGMA_ID) {
                    below.setLiquidTimeCounter(3);
                }
                if (below.getBlockId() != 0) {
                    world.removeBlockIfUnstable(x, y + 1);
                }
                updateLiquidRecursive(x, y + 1, below);
                return;
            }
        }
        if (tile.getLiquidState() > 0) {
            if (x + 1 < world.tilesX) {
                Tile right = world.tiles[x + 1 + y * world.tilesX];
                if (right.getLiquidId() != 0) {
                    if (right.getLiquidId() != tile.getLiquidId()) {
                        liquidCollide(x + 1, y);
                        return;
                    }
                    if (right.getLiquidState() < tile.getLiquidState() - 1) {
                        if (tile.getLiquidState() == FALLING_STATE) {
                            if (right.getLiquidState() != BEGIN_STATE) {
                                right.setLiquidState(BEGIN_STATE);
                                right.setLiquidTimeCounter(1);
                            }
                        } else {
                            tile.setLiquidState(tile.getLiquidState() - 1);
                            if (right.getLiquidId() == WATER_ID) {
                                right.setLiquidTimeCounter(1);
                            } else if (right.getLiquidId() == MAGMA_ID) {
                                right.setLiquidTimeCounter(4);
                            }
                        }
                        updateLiquidRecursive(x + 1, y, right);
                    }
                } else if (!hasLiquidOrSolidBlock(right)) {
                    right.setLiquidId(tile.getLiquidId());
                    tile.setLiquidState(tile.getLiquidState() - 1);
                    if (right.getLiquidState() == SOURCE_STATE) {
                        right.setLiquidState(BEGIN_STATE);
                    }
                    if (right.getLiquidId() == WATER_ID) {
                        right.setLiquidTimeCounter(1);
                    } else if (right.getLiquidId() == MAGMA_ID) {
                        right.setLiquidTimeCounter(4);
                    }
                    if (right.getBlockId() != 0) {
                        world.removeBlockIfUnstable(x + 1, y);
                    }
                    updateLiquidRecursive(x + 1, y, right);
                }
            }
            if (x - 1 > 0) {
                Tile left = world.tiles[x - 1 + y * world.tilesX];
                if (left.getLiquidId() != 0) {
                    if (left.getLiquidId() != tile.getLiquidId()) {
                        liquidCollide(x - 1, y);
                        return;
                    }
                    if (left.getLiquidState() < tile.getLiquidState() - 1) {
                        if (tile.getLiquidState() == FALLING_STATE) {
                            if (left.getLiquidState() != BEGIN_STATE) {
                                left.setLiquidState(BEGIN_STATE);
                            }
                        } else {
                            tile.setLiquidState(tile.getLiquidState() - 1);
                            if (left.getLiquidId() == WATER_ID) {
                                left.setLiquidTimeCounter(1);
                            } else if (left.getLiquidId() == MAGMA_ID) {
                                left.setLiquidTimeCounter(4);
                            }
                        }
                        updateLiquidRecursive(x - 1, y, left);
                    }
                } else if (!hasLiquidOrSolidBlock(left)) {
                    left.setLiquidId(tile.getLiquidId());
                    tile.setLiquidState(tile.getLiquidState() - 1);
                    if (left.getLiquidState() == SOURCE_STATE) {
                        left.setLiquidState(BEGIN_STATE);
                    }
                    if (left.getLiquidId() == WATER_ID) {
                        left.setLiquidTimeCounter(0);
                    } else if (left.getLiquidId() == MAGMA_ID) {
                        left.setLiquidTimeCounter(3);
                    }
                    if (left.getBlockId() != 0) {
                        world.removeBlockIfUnstable(x - 1, y);
                    }
                    updateLiquidRecursive(x - 1, y, left);
                }
            }
        }
    }

    private void checkSourceSpecial(int x, int y, Tile tile) {
        if (tile.getLiquidState() == FALLING_STATE) {
            if (y - 1 > 0) {
                Tile above = world.tiles[x + (y - 1) * world.tilesX];
                if (above.getLiquidId() == 0) {
                    tile.setLiquidId(0);
                }
            }
            return;
        }
        boolean leftHigher = false;
        boolean rightHigher = false;
        if (x - 1 > 0) {
            Tile left = world.tiles[x - 1 + y * world.tilesX];
            if (left.getLiquidId() != 0 && tile.getLiquidState() < left.getLiquidState()) {
                leftHigher = true;
            }
        }
        if (x + 1 < world.tilesX) {
            Tile right = world.tiles[x + 1 + y * world.tilesX];
            if (right.getLiquidId() != 0 && tile.getLiquidState() < right.getLiquidState()) {
                rightHigher = true;
            }
        }
        if (!leftHigher && !rightHigher) {
            if (tile.getLiquidState() == 0) {
                tile.setLiquidId(0);
            } else {
                tile.setLiquidState(tile.getLiquidState() - 1);
            }
        }
    }

    private void checkSource(int x, int y, Tile tile) {
        if (tile.getLiquidState() == FALLING_STATE) {
            if (y - 1 > 0) {
                Tile above = world.tiles[x + (y - 1) * world.tilesX];
                if (above.getLiquidId() == 0) {
                    tile.setLiquidId(0);
                }
            }
            return;
        }
        boolean leftHigher = false;
        boolean rightHigher = false;
        Tile left = null;
        if (x - 1 > 0) {
            left = world.tiles[x - 1 + y * world.tilesX];
            if (left.getLiquidId() != 0 && tile.getLiquidState() < left.getLiquidState()) {
                leftHigher = true;
            }
        }
        if (x + 1 < world.tilesX) {
            Tile right = world.tiles[x + 1 + y * world.tilesX];
            if (right.getLiquidId() != 0 && tile.getLiquidState() < right.getLiquidState()) {
                rightHigher = true;
            }
        }
        if (!leftHigher && !rightHigher) {
            if (tile.getLiquidState() == 0) {
                tile.setLiquidId(0);
            } else {
                tile.setLiquidState(tile.getLiquidState() - 1);
                if (left != null && left.getLiquidId() != 0 && prevLiquidState == tile.getLiquidState()) {
                    if (prevLiquidState <= 0) {
                        prevLiquidState = -1;
                    } else {
                        prevLiquidState -= 1;
                    }
                    checkSource(x - 1, y, left);
                }
            }
        }
    }

    private void checkSideLiquid(Tile tile, int x, int y, int side) {
        Tile neighbour = world.tiles[x + y * world.tilesX];
        if (neighbour.getLiquidId() != 0) {
            if (neighbour.getLiquidId() != tile.getLiquidId()) {
                liquidCollide(x, y);
            } else if (neighbour.getLiquidState() < tile.getLiquidState() - 1) {
                if (tile.getLiquidState() == FALLING_STATE) {
                    if (neighbour.getLiquidState() != BEGIN_STATE) {
                        neighbour.setLiquidState(BEGIN_STATE);
                    }
                } else {
                    tile.setLiquidState(tile.getLiquidState() - 1);
                    if (neighbour.getLiquidId() == WATER_ID) {
                        neighbour.setLiquidTimeCounter(1);
                    } else if (neighbour.getLiquidId() == MAGMA_ID) {
                        neighbour.setLiquidTimeCounter(4);
                    }
                    if (side == 0) {
                        neighbour.setLiquidTimeCounter(neighbour.getLiquidTimeCounter() - 1);
                    }
                }
            }
        } else if (!hasLiquidOrSolidBlock(neighbour)) {
            neighbour.setLiquidId(tile.getLiquidId());
            tile.setLiquidState(tile.getLiquidState() - 1);
            if (neighbour.getLiquidState() == SOURCE_STATE) {
                neighbour.setLiquidState(BEGIN_STATE);
            }
            if (neighbour.getLiquidId() == WATER_ID) {
                neighbour.setLiquidTimeCounter(1);
            } else if (neighbour.getLiquidId() == MAGMA_ID) {
                neighbour.setLiquidTimeCounter(4);
            }
            if (side == 0) {
                neighbour.setLiquidTimeCounter(neighbour.getLiquidTimeCounter() - 1);
            }
            if (neighbour.getBlockId() != 0) {
                world.removeBlockIfUnstable(x, y);
            }
        }
    }

    private void liquidCollide(int x, int y) {
        Tile tile = world.tiles[x + y * world.tilesX];
        Block block = Block.BLOCKS[tile.getBlockId()];
        if (block != null && block.strength == Float.MAX_VALUE) {
            world.removeLiquid(x, y);
            return;
        }
        if (block != null) {
            world.removeBlock(x, y, block);
        }
        if (tile.getLiquidId() == MAGMA_ID && tile.getLiquidState() == SOURCE_STATE) {
            world.setBlock(x, y, Block.OBSIDIAN);
        } else {
            world.setBlock(x, y, Block.COBBLESTONE);
        }
    }

    private boolean hasLiquidOrSolidBlock(Tile tile) {
        if (tile.getLiquidId() != 0) {
            return true;
        }
        if (tile.getBlockId() != 0) {
            Block block = Block.BLOCKS[tile.getBlockId()];
            if (block != null && block.hard) {
                return true;
            }
        }
        return false;
    }
}
