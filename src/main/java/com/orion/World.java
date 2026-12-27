package com.orion;

import java.util.ArrayList;

public final class World {
    public static final int TILE = Tile.SIZE;
    public static final int WIDTH = 600;
    public static final int HEIGHT = 500;

    public final int tilesX = WIDTH;
    public final int tilesY = HEIGHT;
    public final int borderX = tilesX * TILE;
    public final int borderY = tilesY * TILE;

    public final Tile[] tiles = new Tile[tilesX * tilesY];
    public WorldGenerator generator;
    public int spawnPlayerX;
    public int spawnPlayerY;
    public boolean generated;
    public boolean blocksChanged;
    public final ArrayList<ItemEntity> itemEntities = new ArrayList<>();
    public final Liquids liquids = new Liquids(this);
    private final ArrayList<int[]> fallingTrees = new ArrayList<>();

    public World() {
        for (int i = 0; i < tiles.length; i++) {
            tiles[i] = new Tile();
        }
        Random.randomize();
        generator = new EarthWorldGenerator(this);
        generator.init();
        setDefaultSpawnPlayer();
        generator.generate();
        generated = true;
        settleLiquids();
    }

    /** Port of World.prepareToGame: let the generated lakes settle before the game starts. */
    public void settleLiquids() {
        for (int x = 0; x < tilesX; x++) {
            for (int y = tilesY - 1; y >= 0; y--) {
                Tile tile = tiles[x + y * tilesX];
                if (tile.getLiquidId() != 0 && tile.getLiquidState() == Liquids.SOURCE_STATE) {
                    liquids.updateLiquidRecursive(x, y, tile);
                }
            }
        }
    }

    public void reset() {
        for (Tile tile : tiles) {
            tile.data = 0;
            tile.additionalData = 0;
        }
    }

    public void setDefaultSpawnPlayer() {
        spawnPlayerX = (int) (tilesX * 0.5);
        spawnPlayerY = 14;
    }

    public void setWall(int x, int y, Wall wall) {
        Tile tile = tiles[x + y * tilesX];
        tile.setWallId(wall.id);
        tile.setWallTextureIndex(wall.getTextureIndex(x, y));
    }

    public void removeWall(int x, int y) {
        tiles[x + y * tilesX].setWallId(0);
    }

    public void setBlock(int x, int y, Block block) {
        setBlock(x, y, block, 0);
    }

    public void setBlock(int x, int y, Block block, int data) {
        Tile tile = tiles[x + y * tilesX];
        tile.setBlockId(block.id);
        // StalactiteBlock.initBlockData returns data unchanged (shape in bits 6-7, half in bit 0).
        tile.setBlockData(block == Block.STALACTITE || block == Block.CHEST ? data : block.initBlockData(data));
        if (block.hard && tile.getLiquidId() != 0) {
            removeLiquid(x, y);
        }
        blocksChanged = true;
    }

    public void removeBlock(int x, int y, Block block) {
        Tile tile = tiles[x + y * tilesX];
        tile.setBlockId(0);
        tile.setBlockData(0);
        blocksChanged = true;
    }

    /** Port of World.dropTileItem: the dropped block becomes an item entity on the ground. */
    public void dropTileItem(int x, int y, Block block) {
        itemEntities.add(new ItemEntity(x * TILE, y * TILE, block, ItemEntity.TILE_ACCELERATION_TYPE));
    }

    /** Port of World.removeItem: breaks the block with the drop rules of the original. */
    public boolean removeBlockWithDrop(int x, int y, boolean drop) {
        if (x < 0 || x >= tilesX || y < 0 || y >= tilesY) {
            return false;
        }
        Tile tile = tiles[x + y * tilesX];
        int id = tile.getBlockId();
        if (id == 0) {
            return false;
        }
        Block block = Block.BLOCKS[id];
        int data = tile.getBlockData();
        if (block == Block.TREE) {
            TreeLogic.removeTree(this, x, y, data, drop);
            return drop;
        }
        if (block == Block.STALACTITE) {
            // Port of StalactiteItem.removeItem: both halves of the two-tile icicle are removed.
            int top = y - (data & 1);
            if (top + 1 < tilesY) {
                removeBlock(x, top, Block.STALACTITE);
                removeBlock(x, top + 1, Block.STALACTITE);
            }
            if (drop) {
                dropTileItem(x, top, Block.STALACTITE);
            }
            return drop;
        }
        removeBlock(x, y, block);
        if (y + 1 < tilesY && tiles[x + (y + 1) * tilesX].getBlockId() == Block.STALACTITE.id) {
            // Port of StalactiteItem.checkPlaced: no support above -> the icicle falls off.
            removeBlockWithDrop(x, y + 1, true);
        }
        if (!drop) {
            return false;
        }
        if (block == Block.LEAVES) {
            if (Random.probability() < 0.05) {
                dropTileItem(x, y, Block.TREE_SEEDLING);
                return true;
            }
            return false;
        }
        Block dropped = getDroppedBlock(block);
        if (dropped == null) {
            return false;
        }
        dropTileItem(x, y, dropped);
        return true;
    }

    /**
     * Port of Block.getDroppedItem: GrassBlock drops DIRT, TallGrassBlock drops nothing
     * (the original only gives a 10% carrot seed, which the port has no item for).
     */
    public static Block getDroppedBlock(Block block) {
        if (block == null) {
            return null;
        }
        if (block == Block.GRASS) {
            return Block.DIRT;
        }
        if (block == Block.TALL_GRASS) {
            return null;
        }
        return block;
    }

    /** Port of World.removeBlockIfUnstable. */
    public void removeBlockIfUnstable(int x, int y) {
        if (x < 0 || x >= tilesX || y < 0 || y >= tilesY) {
            return;
        }
        Tile tile = tiles[x + y * tilesX];
        if (tile.getBlockId() == 0) {
            return;
        }
        Block block = Block.BLOCKS[tile.getBlockId()];
        if (block != null && block.unstable) {
            removeBlockWithDrop(x, y, true);
        }
    }

    /** Port of World.addFallingTree. */
    public void addFallingTree(int x, int y) {
        fallingTrees.add(new int[] {x, y});
    }

    /** Port of the falling tree pass of World.update. */
    public void updateFallingTrees() {
        if (fallingTrees.isEmpty()) {
            return;
        }
        ArrayList<int[]> pending = new ArrayList<>(fallingTrees);
        fallingTrees.clear();
        for (int[] point : pending) {
            TreeLogic.fallTree(this, point[0], point[1]);
        }
    }

    /**
     * Sand and clay crumble: with no support under them they fall one tile
     * per pass until they land on a solid block (sinking through liquid,
     * which swaps upward). Grass/dirt (dёrn) does NOT fall. Rows grow
     * downward, so support is at y + 1.
     */
    public void updateFallingBlocks(int minTileX, int maxTileX, int minTileY, int maxTileY) {
        int x0 = Math.max(0, minTileX);
        int x1 = Math.min(tilesX, maxTileX);
        int y0 = Math.max(0, minTileY);
        int y1 = Math.min(tilesY - 1, maxTileY);
        // Bottom-up so a falling column moves as one, not tile by tile.
        for (int y = y1 - 1; y >= y0; y--) {
            for (int x = x0; x < x1; x++) {
                Tile tile = tiles[x + y * tilesX];
                int id = tile.getBlockId();
                if (id != Block.SAND.id && id != Block.CLAY.id) {
                    continue;
                }
                Tile below = tiles[x + (y + 1) * tilesX];
                if (below.getBlockId() != 0) {
                    continue;
                }
                int data = tile.getBlockData();
                int liquidId = below.getLiquidId();
                int liquidState = below.getLiquidState();
                below.setBlockId(id);
                below.setBlockData(data);
                below.setLiquidId(0);
                tile.setBlockId(0);
                tile.setBlockData(0);
                if (liquidId != 0) {
                    tile.setLiquidId(liquidId);
                    tile.setLiquidState(liquidState);
                }
                blocksChanged = true;
                // Plants standing on the falling block follow it down.
                if (y > 0) {
                    Tile above = tiles[x + (y - 1) * tilesX];
                    int aboveId = above.getBlockId();
                    Block aboveBlock = aboveId == 0 ? null : Block.BLOCKS[aboveId];
                    if (aboveBlock != null && aboveBlock.unstable && tile.getLiquidId() == 0) {
                        int aboveData = above.getBlockData();
                        tile.setBlockId(aboveId);
                        tile.setBlockData(aboveData);
                        above.setBlockId(0);
                        above.setBlockData(0);
                    }
                }
            }
        }
    }

    /** Port of the liquid part of World.updateTiles: tiles around the view are simulated. */
    public void updateLiquids(int minTileX, int maxTileX, int minTileY, int maxTileY) {
        int x0 = Math.max(0, minTileX);
        int x1 = Math.min(tilesX, maxTileX);
        int y0 = Math.max(0, minTileY);
        int y1 = Math.min(tilesY, maxTileY);
        for (int x = x0; x < x1; x++) {
            for (int y = y1 - 1; y >= y0; y--) {
                Tile tile = tiles[x + y * tilesX];
                if (tile.getLiquidId() != 0) {
                    if (tile.getLiquidTimeCounter() == 0) {
                        liquids.updateLiquid(x, y, tile);
                    }
                    if (tile.getLiquidTimeCounter() != 0) {
                        tile.setLiquidTimeCounter(tile.getLiquidTimeCounter() - 1);
                    }
                }
            }
        }
        liquids.prevLiquidState = -1;
        liquids.equalizeArea((x0 + x1) / 2, (y0 + y1) / 2,
            Math.max(x1 - x0, y1 - y0) / 2);
    }

    public void setLiquid(int x, int y, int liquidId) {
        Tile tile = tiles[x + y * tilesX];
        tile.setLiquidId(liquidId);
        tile.setLiquidState(7);
        if (tile.getLiquidId() == 1) {
            tile.setLiquidTimeCounter(1 - 1);
        } else if (tile.getLiquidId() == 2) {
            tile.setLiquidTimeCounter(4);
        }
    }

    public void removeLiquid(int x, int y) {
        tiles[x + y * tilesX].setLiquidId(0);
    }

    public boolean hasEmptyWall(int x, int y) {
        if (x < 0 || x >= tilesX || y < 0 || y >= tilesY) {
            return false;
        }
        return tiles[x + y * tilesX].getWallId() == 0;
    }

    public boolean hasOpaqueWall(int x, int y) {
        if (x < 0 || x >= tilesX || y < 0 || y >= tilesY) {
            return false;
        }
        int wallId = tiles[x + y * tilesX].getWallId();
        return wallId != 0 && Wall.WALLS[wallId].opaque;
    }

    public boolean hasEmptyBlock(int x, int y) {
        if (x < 0 || x >= tilesX || y < 0 || y >= tilesY) {
            return false;
        }
        return tiles[x + y * tilesX].getBlockId() == 0;
    }

    public boolean hasBlock(int x, int y, Block block) {
        if (x < 0 || x >= tilesX || y < 0 || y >= tilesY) {
            return false;
        }
        return tiles[x + y * tilesX].getBlockId() == block.id;
    }

    public boolean hasHardBlock(int x, int y) {
        if (x < 0 || x >= tilesX || y < 0 || y >= tilesY) {
            return false;
        }
        Block block = Block.BLOCKS[tiles[x + y * tilesX].getBlockId()];
        return block != null && block.hard;
    }

    /** Port of World.onlyBlocks: every tile of the rectangle holds the given block id. */
    public boolean onlyBlocks(int x, int y, int w, int h, int blockId) {
        if (x < 0 || x >= tilesX || y < 0 || y >= tilesY) {
            return false;
        }
        int maxX = x + w;
        int maxY = y + h;
        if (maxX < 0 || maxX > tilesX || maxY < 0 || maxY > tilesY) {
            return false;
        }
        for (int i = x; i < maxX; i++) {
            for (int j = y; j < maxY; j++) {
                if (tiles[i + j * tilesX].getBlockId() != blockId) {
                    return false;
                }
            }
        }
        return true;
    }

    public boolean hasHardSolidBlock(int x, int y) {
        if (x < 0 || x >= tilesX || y < 0 || y >= tilesY) {
            return false;
        }
        Block block = Block.BLOCKS[tiles[x + y * tilesX].getBlockId()];
        return block != null && block.hard && block.solid;
    }

    public boolean hasWallOrHardBlock(int x, int y) {
        if (x < 0 || x >= tilesX || y < 0 || y >= tilesY) {
            return false;
        }
        Tile tile = tiles[x + y * tilesX];
        if (tile.getWallId() != 0) {
            return true;
        }
        Block block = Block.BLOCKS[tile.getBlockId()];
        return block != null && block.hard;
    }

    public boolean hasLiquid(int x, int y) {
        if (x < 0 || x >= tilesX || y < 0 || y >= tilesY) {
            return false;
        }
        return tiles[x + y * tilesX].getLiquidId() != 0;
    }

    /** Port of World.hasLiquids: clamps the rectangle to the world and checks for any liquid. */
    public boolean hasLiquids(int x, int y, int w, int h) {
        if (x < 0) {
            x = 0;
        }
        if (x >= tilesX) {
            x = tilesX - 1;
        }
        if (y < 0) {
            y = 0;
        }
        if (y >= tilesY) {
            y = tilesY - 1;
        }
        int maxX = Math.min(tilesX, x + w);
        int maxY = Math.min(tilesY, y + h);
        for (int i = x; i < maxX; i++) {
            for (int j = y; j < maxY; j++) {
                if (tiles[i + j * tilesX].getLiquidId() != 0) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Port of World.hasBlocks. */
    public boolean hasBlocks(int x, int y, int w, int h, int blockId) {
        if (x < 0) {
            x = 0;
        }
        if (x >= tilesX) {
            x = tilesX - 1;
        }
        if (y < 0) {
            y = 0;
        }
        if (y >= tilesY) {
            y = tilesY - 1;
        }
        int maxX = Math.min(tilesX, x + w);
        int maxY = Math.min(tilesY, y + h);
        for (int i = x; i < maxX; i++) {
            for (int j = y; j < maxY; j++) {
                if (tiles[i + j * tilesX].getBlockId() == blockId) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Port of World.hasHardBlocks. */
    public boolean hasHardBlocks(int x, int y, int w, int h) {
        if (x < 0) {
            x = 0;
        }
        if (x >= tilesX) {
            x = tilesX - 1;
        }
        if (y < 0) {
            y = 0;
        }
        if (y >= tilesY) {
            y = tilesY - 1;
        }
        int maxX = Math.min(tilesX, x + w);
        int maxY = Math.min(tilesY, y + h);
        for (int i = x; i < maxX; i++) {
            for (int j = y; j < maxY; j++) {
                Block block = Block.BLOCKS[tiles[i + j * tilesX].getBlockId()];
                if (block != null && block.hard) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Port of World.onlyEmptyBlocks. */
    public boolean onlyEmptyBlocks(int x, int y, int w, int h) {
        if (x < 0 || x >= tilesX || y < 0 || y >= tilesY) {
            return false;
        }
        int maxX = x + w;
        int maxY = y + h;
        if (maxX < 0 || maxX > tilesX || maxY < 0 || maxY > tilesY) {
            return false;
        }
        for (int i = x; i < maxX; i++) {
            for (int j = y; j < maxY; j++) {
                if (tiles[i + j * tilesX].getBlockId() != 0) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Port of World.onlyEmptyWalls. */
    public boolean onlyEmptyWalls(int x, int y, int w, int h) {
        if (x < 0 || x >= tilesX || y < 0 || y >= tilesY) {
            return false;
        }
        int maxX = x + w;
        int maxY = y + h;
        if (maxX < 0 || maxX > tilesX || maxY < 0 || maxY > tilesY) {
            return false;
        }
        for (int i = x; i < maxX; i++) {
            for (int j = y; j < maxY; j++) {
                if (tiles[i + j * tilesX].getWallId() != 0) {
                    return false;
                }
            }
        }
        return true;
    }

    public boolean isSolid(int displayTileX, int displayTileY) {
        int y = tilesY - 1 - displayTileY;
        if (displayTileX < 0 || displayTileX >= tilesX || y < 0 || y >= tilesY) {
            return false;
        }
        Block block = Block.BLOCKS[tiles[displayTileX + y * tilesX].getBlockId()];
        return block != null && block.solid;
    }
}
